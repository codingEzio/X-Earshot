"""Local Bose QC Ultra Headphones (2nd Gen) CLI shared by the app."""

import argparse
from contextlib import contextmanager
import fcntl
import json
from pathlib import Path
import sys
import time

from IOBluetooth import IOBluetoothDevice
import pybmap
from pybmap.errors import BmapError

PRODUCT_ID = 0x4082
MAX_NOISE = 10
EQ_RANGE = range(-10, 11)


def target():
    devices = [d for d in IOBluetoothDevice.pairedDevices() or []
               if d.productID() == PRODUCT_ID]
    connected = {d.getAddressString() for d in devices if d.isConnected()}
    choices = connected or {d.getAddressString() for d in devices}
    choices.discard(None)
    if not choices:
        raise RuntimeError("Turn on your QC Ultra Headphones (2nd Gen) and pair them in System Settings → Bluetooth.")
    if len(choices) != 1:
        raise RuntimeError("Connect one pair of QC Ultra Headphones (2nd Gen) in System Settings → Bluetooth.")
    return next(iter(choices))


@contextmanager
def exclusive_access():
    cache = Path.home() / "Library" / "Caches" / "io.github.codingezio.x-earshot"
    cache.mkdir(mode=0o700, parents=True, exist_ok=True)
    with (cache / "device.lock").open("a") as lock:
        try:
            fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        except BlockingIOError:
            raise RuntimeError("Another X-Earshot request is in progress. Try again after it finishes.") from None
        yield


def snapshot(device):
    mode_index = device.mode_idx()
    if mode_index is None:
        raise RuntimeError("The headphones did not report their current listening mode.")
    mode_names = {0: "Quiet", 1: "Aware", 2: "Immersion", 3: "Cinema", 255: "Manual"}
    mode = mode_names.get(mode_index)
    if mode is None:
        profile = device.modes().get(mode_index)
        mode = profile.name if profile and profile.name else "Custom"
    settings = device.audio_settings()
    if settings is None or not 0 <= settings.cnc_level <= MAX_NOISE:
        raise RuntimeError("The headphones did not report a valid noise cancellation level.")
    values = {band.band_id: band.current for band in device.eq() or []}
    if any(values.get(band) not in EQ_RANGE for band in range(3)):
        raise RuntimeError("The headphones did not report all three EQ bands.")
    return {
        "mode": mode,
        "modeIndex": mode_index,
        "noise": MAX_NOISE - settings.cnc_level,
        "noiseActive": settings.anc_toggle and not settings.wind_block,
        "eq": [values[band] for band in range(3)],
    }


def execute(device, args):
    if args.command in ("quiet", "aware"):
        device.set_mode(args.command)
        expected = ("modeIndex", 0 if args.command == "quiet" else 1)
    elif args.command == "noise":
        settings = device.audio_settings()
        if settings is None or not settings.anc_toggle or settings.wind_block:
            raise RuntimeError("Select Quiet before adjusting the level. ANC Off or Wind Block is active.")
        device.set_cnc(MAX_NOISE - args.level)
        expected = ("noise", args.level)
    elif args.command == "eq":
        device.set_eq(*args.bands)
        expected = ("eq", args.bands)
    else:
        return snapshot(device)

    state = snapshot(device)
    if state[expected[0]] != expected[1]:
        # Some firmware applies a preset asynchronously after acknowledging it.
        time.sleep(0.15)
        state = snapshot(device)
    if state[expected[0]] != expected[1]:
        raise RuntimeError("The headphones did not confirm that change. Refresh to check their current settings.")
    return state


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("status", help="Read listening mode, ANC level and EQ.")
    commands.add_parser("quiet", help="Select Quiet mode (maximum ANC).")
    commands.add_parser("aware", help="Select Aware mode (transparency).")
    noise = commands.add_parser("noise", help="Adjust ANC, from 0 (more ambient sound) to 10 (maximum ANC).")
    noise.add_argument("level", type=int, choices=range(MAX_NOISE + 1))
    eq = commands.add_parser("eq", help="Set Bass, Mid and Treble from -10 to +10.")
    eq.add_argument("bands", nargs=3, metavar="VALUE", type=int, choices=EQ_RANGE)
    args = parser.parse_args()

    try:
        with exclusive_access(), pybmap.connect(target(), device_type="qc_ultra2") as device:
            print(json.dumps(execute(device, args)))
    except (BmapError, ValueError, RuntimeError, OSError) as error:
        print(f"{error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
