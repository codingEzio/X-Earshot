"""Local headphone controls shared by X-Earshot and the CLI."""

import argparse
from contextlib import contextmanager
import fcntl
import json
from pathlib import Path
import subprocess
import sys
import time

from IOBluetooth import IOBluetoothDevice
import pybmap
from pybmap.catalog import lookup_device
from pybmap.devices import get_device
from pybmap.errors import BmapError

MAX_NOISE = 10
EQ_RANGE = range(-10, 11)


def target():
    supported = {}
    for device in IOBluetoothDevice.pairedDevices() or []:
        address = device.getAddressString()
        profile = lookup_device(device.productID())
        if address and profile and profile.config and profile.category in ("headphones", "earbuds"):
            supported[address] = (device, profile)
    connected = [item for item in supported.values() if item[0].isConnected()]
    choices = connected or list(supported.values())
    if not choices:
        raise RuntimeError("Pair supported headphones in Bluetooth Settings.")
    if len(choices) != 1:
        raise RuntimeError("Connect one supported headset in Bluetooth Settings.")
    device, profile = choices[0]
    return device.getAddressString(), profile


def volume(level):
    if level is not None:
        subprocess.run(
            ["/usr/bin/osascript", "-e", f"set volume output volume {level}"],
            check=True, capture_output=True, timeout=4,
        )
    output = subprocess.check_output(
        ["/usr/bin/osascript", "-e", "output volume of (get volume settings)"],
        text=True, timeout=4,
    ).strip()
    if not output.isdecimal() or not 0 <= int(output) <= 100:
        raise RuntimeError("The current audio output does not report a volume.")
    return {"volume": int(output)}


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


def snapshot(device, features):
    anr = device.anr() if device.has_feature("anr") else None
    if anr in ("high", "low", "off", "wind"):
        return {"mode": anr, "selectedMode": anr, "modeIndex": None, "modes": ["high", "low", "off"],
                "noise": None, "noiseActive": False, "eq": None}

    mode_index = device.mode_idx() if device.has_feature("current_mode") else None
    presets = device.preset_modes
    modes = [name for name in ("quiet", "aware") if name in presets and mode_index is not None]
    mode = next((name for name in modes if presets[name]["idx"] == mode_index), None)
    settings = device.audio_settings() if device.has_feature("audio_settings") and device.has_feature("cnc") else None
    active = bool(settings and settings.anc_toggle and not settings.wind_block)
    noise = (MAX_NOISE - settings.cnc_level
             if settings and 0 <= settings.cnc_level <= MAX_NOISE else None)
    eq_config = features.get("eq", {})
    bands = device.eq() if eq_config.get("builder") and not eq_config.get("read_only") else None
    values = {band.band_id: band.current for band in bands or []}
    eq = [values[band] for band in range(3)] if all(values.get(band) in EQ_RANGE for band in range(3)) else None
    mode_title = mode.title() if mode else None
    if mode_index is not None and mode_title is None:
        mode_title = next((name.title() for name, preset in presets.items()
                           if preset["idx"] == mode_index), "Manual" if mode_index == 255 else "Custom")
    return {"mode": mode_title, "selectedMode": mode, "modeIndex": mode_index, "modes": modes,
            "noise": noise, "noiseActive": active, "eq": eq}


def execute(device, args, features):
    state = snapshot(device, features)
    if args.command == "status":
        return state
    if args.command in ("quiet", "aware", "anr"):
        mode = args.level if args.command == "anr" else args.command
        if mode not in state["modes"]:
            raise RuntimeError("This listening mode is unavailable.")
        if state["selectedMode"] == mode:
            return state
        if args.command == "anr":
            device.set_anr(mode)
        else:
            device.set_mode(mode)
        expected = ("selectedMode", mode)
    elif args.command == "noise":
        if state["noise"] is None or not state["noiseActive"]:
            raise RuntimeError("Select Quiet before adjusting the level. ANC Off or Wind Block is active.")
        device.set_cnc(MAX_NOISE - args.level)
        expected = ("noise", args.level)
    else:
        if state["eq"] is None:
            raise RuntimeError("This headset does not report an adjustable equalizer.")
        device.set_eq(*args.bands)
        expected = ("eq", args.bands)

    state = snapshot(device, features)
    if state[expected[0]] != expected[1]:
        # Some firmware applies a preset asynchronously after acknowledging it.
        time.sleep(0.15)
        state = snapshot(device, features)
    if state[expected[0]] != expected[1]:
        raise RuntimeError("The headphones did not confirm that change. Refresh to check their current settings.")
    return state


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("status", help="Read listening mode, ANC level and EQ.")
    commands.add_parser("quiet", help="Select Quiet mode (maximum ANC).")
    commands.add_parser("aware", help="Select Aware mode (transparency).")
    anr = commands.add_parser("anr", help="Set QC35 noise cancellation.")
    anr.add_argument("level", choices=("high", "low", "off"))
    volume_command = commands.add_parser("volume", help="Read or set the current Mac output volume.")
    volume_command.add_argument("level", nargs="?", type=int, choices=range(101), metavar="0–100")
    noise = commands.add_parser("noise", help="Adjust ANC, from 0 (more ambient sound) to 10 (maximum ANC).")
    noise.add_argument("level", type=int, choices=range(MAX_NOISE + 1))
    eq = commands.add_parser("eq", help="Set Bass, Mid and Treble from -10 to +10.")
    eq.add_argument("bands", nargs=3, metavar="VALUE", type=int, choices=EQ_RANGE)
    args = parser.parse_args()

    try:
        if args.command == "volume":
            result = volume(args.level)
        else:
            with exclusive_access():
                address, profile = target()
                with pybmap.connect(address, device_type=profile.config) as device:
                    result = {"name": profile.name, **execute(device, args, get_device(profile.config).FEATURES)}
        print(json.dumps(result))
    except (BmapError, ValueError, RuntimeError, OSError, subprocess.SubprocessError) as error:
        print(f"{error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
