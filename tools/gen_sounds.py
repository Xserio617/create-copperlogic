"""The sounds of motors, generators and electric machines, made from sine waves and filtered noise. No recordings.

Every loop is four seconds long and built only from waves that fit into it a whole number of times, so it has no seam.
Run: python tools/gen_sounds.py    needs numpy and ffmpeg
"""
import subprocess
from pathlib import Path

import numpy as np

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/create_circuit/sounds"
RATE, SECONDS = 44100, 4
N = RATE * SECONDS
T = np.arange(N) / RATE
RNG = np.random.default_rng(7)


def fit(hertz):
    return round(hertz * SECONDS) / SECONDS


def wave(hertz, phase=None):
    return np.sin(2 * np.pi * fit(hertz) * T + (RNG.uniform(0, 2 * np.pi) if phase is None else phase))


def harmonics(hertz, count, fall, odd=1.0):
    """fall: how fast the overtones fade; odd: how much louder the odd ones are."""
    return sum(wave(hertz * n) * (odd if n % 2 else 1) / n ** fall for n in range(1, count + 1))


def noise(low, high, tilt=0.0):
    """Noise between two pitches with soft edges; a negative tilt makes it darker."""
    f = np.fft.rfftfreq(N, 1 / RATE)
    band = 1 / (1 + (low / np.maximum(f, 1)) ** 6) / (1 + (f / high) ** 6) * np.maximum(f / low, 0.01) ** tilt
    out = np.fft.irfft(band * np.exp(2j * np.pi * RNG.random(len(f))), N)
    return out / out.std()


def pulse(hertz, sharp, floor=0.0):
    """Swells and fades at a steady beat, from floor to 1."""
    return floor + (1 - floor) * (0.5 + 0.5 * wave(hertz, 0)) ** sharp


def electric_motor():
    """Brushes on a commutator: a rough buzz, a whine above it and sparks."""
    buzz = harmonics(55, 26, 0.85, 1.5)
    whine = wave(660) * pulse(55, 1, 0.5) + 0.6 * wave(1320) + 0.35 * wave(1375) + 0.25 * wave(1980)
    sparks = noise(2200, 7000, -0.4) * pulse(110, 6)
    return 1.5, buzz * 0.55 + whine * 0.5 + sparks * 0.45 + noise(150, 900) * 0.18


def generator():
    """Heavier than the motor: a mains hum with a turning rotor inside."""
    hum = harmonics(50, 14, 0.7, 0.7) + 0.8 * wave(100)
    slots = (wave(600) + 0.7 * wave(606) + 0.4 * wave(1200)) * pulse(12.5, 1, 0.55)
    return 1.6, hum * 0.7 + slots * 0.4 + noise(200, 1500, -0.5) * pulse(25, 2, 0.4) * 0.5


def large_generator():
    """A turbine hall: a rumble you feel, a slow throb, rushing air and a high whine that beats against itself."""
    rumble = harmonics(27.5, 12, 0.55) * pulse(3.5, 1, 0.6)
    hum = wave(100) + 0.7 * wave(200) + 0.5 * wave(300)
    air = noise(120, 1100, -0.7) * pulse(7, 1, 0.55)
    whine = wave(440) + wave(443) + 0.5 * wave(880) + 0.4 * wave(1322)
    return 1.9, rumble * 0.8 + hum * 0.6 + air * 0.8 + whine * 0.22


def electric_saw():
    """A blade that screams."""
    blade = wave(930) + 0.8 * wave(936) + 0.6 * wave(1860) + 0.45 * wave(2790) + 0.3 * wave(3720)
    teeth = noise(2500, 9000, -0.2) * pulse(46.5, 3, 0.25)
    return 1.6, harmonics(93, 12, 0.9, 1.3) * 0.5 + blade * 0.5 + teeth * 0.5


def gearbox():
    """A motor that turns slow, strong gears; for the Mixer."""
    mesh = harmonics(176, 10, 0.8, 1.2) * pulse(11, 2, 0.35)
    grind = noise(250, 1600, -0.3) * pulse(22, 2, 0.3)
    return 1.7, mesh * 0.6 + grind * 0.6 + harmonics(44, 8, 0.8) * 0.5 + wave(704) * 0.2


def hydraulic_pump():
    """Nine pistons and oil under pressure."""
    pistons = harmonics(216, 9, 0.65) * pulse(24, 1, 0.6)
    oil = noise(900, 5200, -0.5) * pulse(4, 1, 0.6)
    return 1.6, pistons * 0.6 + oil * 0.45 + harmonics(48, 6, 0.7) * 0.6


def pneumatic_arm():
    """A servo that travels up and down in pitch, with puffs of air and a ratchet; for the Deployer."""
    def servo(low, high, times):
        # the pitch follows a cosine, so its phase is known exactly and closes after whole seconds
        mid, reach = fit((low + high) / 2), (high - low) / 2
        return np.sin(2 * np.pi * mid * T + reach / times * np.sin(2 * np.pi * times * T))
    travel = servo(520, 980, 2) + 0.6 * servo(1040, 1960, 2) + 0.35 * servo(1560, 2940, 2)
    beat = (T * 2) % 1
    air = noise(2600, 9500) * np.exp(-beat * 7) * np.minimum(1, beat * 60)
    ratchet = noise(1200, 3600) * np.exp(-((T * 16) % 1) * 14)
    return 1.1, travel * 0.45 + air * 1.6 + ratchet * 0.55 + harmonics(70, 5, 1) * 0.15


def press_hit():
    """The ram lands: a bang, a thump in the floor, steel that rings, and oil flowing back. Not a loop."""
    t = T[:int(RATE * 1.5)]
    n = len(t)
    bang = noise(400, 9000, -0.3)[:n] * np.exp(-t * 55) * 1.6
    thump = np.sin(2 * np.pi * (46 * t + 70 / 22 * (1 - np.exp(-22 * t)))) * np.exp(-t * 7) * 2.4
    ring = sum(np.sin(2 * np.pi * f * t + k) * np.exp(-t * d) * a for k, (f, d, a) in enumerate(
        ((187, 6, 0.8), (311, 7, 0.7), (538, 8, 0.6), (871, 9, 0.5), (1263, 12, 0.4), (1874, 15, 0.3), (2690, 21, 0.25))))
    clank = noise(900, 5000)[:n] * np.exp(-np.maximum(0, t - 0.07) * 45) * (t > 0.07) * 0.5
    oil = noise(1500, 6000, -0.4)[:n] * np.clip((t - 0.25) * 8, 0, 1) * np.exp(-np.maximum(0, t - 0.35) * 5) * 0.16
    return (bang + thump + ring + clank + oil) * np.clip((1.5 - t) * 8, 0, 1)


def write_hit(make):
    sound = np.tanh(make() * 1.1)
    encode(make.__name__, sound * 0.93 / np.abs(sound).max())


def write(make):
    drive, sound = make()
    # driven hard into a soft limit, which is what makes a machine sound loud and rough
    sound = np.tanh(sound / sound.std() * drive * 0.55)
    sound = sound - sound.mean()
    sound *= 0.89 / np.abs(sound).max()
    encode(make.__name__, sound)


def encode(name, sound):
    OUT.mkdir(parents=True, exist_ok=True)
    path = OUT / f"{name}.ogg"
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "1", "-i", "-", "-map_metadata", "-1", "-fflags", "+bitexact",
                    "-c:a", "libvorbis", "-q:a", "5", str(path)], input=sound.astype("<f4").tobytes(), check=True)
    print(f"{path.name}: {path.stat().st_size // 1024} KB, loudness {20 * np.log10(sound.std()):.1f} dB")


if __name__ == "__main__":
    for make in (electric_motor, generator, large_generator, electric_saw, gearbox, hydraulic_pump, pneumatic_arm):
        write(make)
    write_hit(press_hit)
