# Password Cracker

A multi-mode brute-force password cracker built for the Programming 3 course.
Given a password **hash**, it recovers the original password by generating and
hashing candidates until one matches. A single cracking engine runs in several
execution modes so their performance can be measured and compared on identical
inputs.

<p align="center">
  <img src="docs/gui.png" alt="GUI screenshot" width="420">
</p>

## Features
- Recovers a password from its hash (**MD5** or **SHA-256**).
- One engine, multiple modes — **sequential**, **parallel** (multi-threaded),
  and **CUDA** (GPU, in progress) — for fair, like-for-like speed comparisons.
- **Mask attack**: fix known characters at known positions (e.g. `**g*`) to
  collapse the search space.
- **Dictionary pre-pass**: try a wordlist before brute force — use the bundled
  2M-entry list, supply your own file, or disable it entirely.
- Reports attempts, runtime, and the cracked password, with **live,
  interruptible progress**.
- Runs from a **Swing GUI** or a **command-line interface** — the same engine
  sits behind both.

## Status
- ✅ Indexed candidate generation — maps a flat index to the i-th candidate over
  a charset (and back); the shared foundation every mode builds on.
- ✅ Hashing wrapper (MD5 / SHA-256, raw-byte compare).
- ✅ Sequential engine + live progress.
- ✅ Dictionary & mask.
- ✅ Parallel engine (strided work distribution).
- ✅ Swing GUI and CLI front-ends.
- ✅ CUDA support — GPU brute force for MD5 and SHA-256.

## Roadmap
| Stage | Description |
|-------|-------------|
| 1. Candidate generation | Indexed charset enumeration (✅ done) |
| 2. Hashing | MD5 / SHA-256 via `java.security.MessageDigest`, raw-byte compare (✅ done) |
| 3. Sequential engine | Single-threaded crack loop + progress (✅ done) |
| 4. Dictionary & mask | Wordlist pre-pass; fix known characters (✅ done) |
| 5. Parallel engine | Split the index space across CPU threads (✅ done) |
| 6. GUI & CLI | Hash + options in, progress bar, result + timing out (✅ done) |
| 7. CUDA engine | GPU acceleration (separate `.cu`, invoked from Java) (✅ done) |

## Usage

Two front-ends, one engine:
- **GUI (default):** launch with no arguments.
- **CLI:** pass `--cli`, or run in a headless environment (auto-detected). The
  GUI also falls back to the CLI if it fails to initialise.

```
# GUI
java -cp out Main

# CLI
java -cp out Main --cli
```

### Options (shared by both front-ends)
- **Alphabets** — any mix of AZSMALL (a–z), AZLARGE (A–Z), NUMBERS (0–9), SPECIAL.
- **Algorithm** — MD5 or SHA-256.
- **Target hash** — the hex digest to crack.
- **Strategy** — brute-force/dictionary, or a mask.
- **Mask** — `*` marks an unknown position; fixed characters stay in place.
- **Max length** — upper bound on candidate length for brute force.
- **Dictionary** — bundled 2M list, a custom file, or none.
- **Engine mode** — SEQUENTIAL or PARALLEL (CUDA reserved).
- **Cores** — thread count for parallel mode.

Cracking runs on a background thread; progress updates live and can be cancelled
at any time — the **Cancel** button in the GUI, or typing `c` + Enter in the CLI.

> **CUDA mode** runs brute force on an NVIDIA GPU (dictionary and mask run on the
> CPU engine). It shells out to a compiled GPU binary; if that binary is missing
> or no CUDA-capable GPU is present, the mode reports the failure cleanly instead
> of crashing — the CPU modes are unaffected.

## Build
Standard JDK, no external dependencies.
- **IntelliJ:** open the project and run `Main`.
- **Command line:**
  ```
  javac -d out src/*.java
  ```
  The bundled wordlist ships as a classpath resource under `src`, so keep it on
  the classpath when you run (IntelliJ handles this automatically; with plain
  `javac`, copy the resource alongside the compiled classes).

> Built on a current JDK, but written with older versions in mind — it steers
> clear of preview and recent-only APIs. If you need to target an older JDK,
> compiling with `javac --release <N> ...` (where `<N>` is the target version)
> should work.
 
### CUDA (optional, GPU mode)
The GPU code lives in `cuda/` as a standalone `.cu` source and is compiled
separately — Java never compiles it, it only launches the resulting binary.
Requires the NVIDIA CUDA toolkit (`nvcc`) and a CUDA-capable GPU.

```
nvcc -arch=native cuda/crack.cu -o cuda/crack      # Linux
nvcc -arch=native cuda/crack.cu -o cuda/crack.exe  # Windows
```

`-arch=native` targets whatever GPU is present at compile time, so the same
command builds a working binary on any machine (no JIT at launch). Only the
`.cu` **source** is committed; the compiled binaries are gitignored
(`cuda/*.exe`, `cuda/crack`) so each machine rebuilds its own.

## Technologies
- **Java** — standard JDK only, **no external libraries**.
- `java.security` (hashing), `java.util.concurrent` (parallel mode),
  `java.nio.charset`, `javax.swing` (GUI).
- **CUDA / C** for the GPU mode, compiled separately and called from Java.
- Developed in **IntelliJ IDEA** on Windows; built to run on Linux (Ubuntu) too.

## Design notes
- **Decoupled engine.** Candidate generation, hashing, and the crack loop are
  independent pieces. Candidates are addressed by a single integer index, so any
  worker — CPU thread or GPU core — can be handed a strided slice of the search
  space with no coordination. This is what lets one engine serve every mode.
- **CUDA as a backend, not a rewrite.** Because work is addressed by a flat
  index, the GPU mode is just another backend: Java hands the charset, hash, and
  bounds to a compiled kernel over ProcessBuilder, and the kernel runs the same
  index-to-candidate-to-hash-to-compare loop as a CPU worker, tens of thousands
  at once. The GPU's grid-stride loop is the strided slicing; atomicCAS on the
  found-flag is first-finder-wins; the CPU engine's atomics have exact GPU twins.
- **Why stride, not contiguous slicing?** Candidates are *computed* from their
  index, not looked up. Contiguous blocks split the work evenly by count, but not
  by *kind*: the first worker would get all the short-password indices and finish
  the real work while the others churn through long candidates that rarely match.
  Striding (interleaving indices) spreads the useful work across all workers.
  Stride costs cache locality in general, but since candidates are generated
  rather than fetched from a data structure, that cost doesn't apply here — so
  it's pure upside.
- **Overflow ceiling.** Indices are flat `long` values, so the searchable space
  is capped at `Long.MAX_VALUE` (~N^9 for a 94-character charset). Inputs that
  would exceed this are rejected up front rather than silently overflowing.
- **Mask has precedence over the dictionary.** A mask heavily reduces the space
  the brute force runs over, which is far more efficient than a dictionary
  pre-pass; so when a mask is given it pins the length and skips the dictionary
  entirely. Applies to both sequential and parallel modes.
- Default dictionary taken from https://github.com/duyet/bruteforce-database.
