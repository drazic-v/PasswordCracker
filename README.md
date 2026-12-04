# Password Cracker

A multi-mode brute-force password cracker built for the Programming 3 course.
Given a password **hash**, it recovers the original password by generating and
hashing candidates until one matches. The same cracking engine runs in several
execution modes so their performance can be measured and compared.

## Goals
- Recover a password from its hash (MD5 / SHA-256).
- Run the **same engine** across modes — sequential, multi-threaded, and GPU —
  to compare speed on identical inputs.
- Support masks and a dictionary pre-pass to shrink the search space.
- Report attempts, runtime, and a "time to crack" estimate, with live,
  interruptible progress.

## Status
🚧 In development.
- ✅ `CandidateGenerator` — maps a flat index to the i-th candidate over a
  charset (and back), the shared foundation every mode builds on.
- ✅ Hashing wrapper, core engine loop, and CLI.
- ⬜ Work distributor, parallel engine solution
- ⬜ Dictionary & mask

## Roadmap
| Stage | Description |
|-------|-------------|
| 1. Candidate generation | Indexed charset enumeration (✅ done) |
| 2. Hashing | MD5 / SHA-256 via `java.security.MessageDigest`, raw-byte compare (✅ done) |
| 3. Sequential engine | Single-threaded crack loop + progress (✅ done) |
| 4. Dictionary & mask | Wordlist pre-pass; fix known characters |
| 5. Parallel engine | Split the index space across CPU threads |
| 6. CUDA engine | GPU acceleration (separate `.cu`, invoked from Java) |
| 7. GUI | Hash + options in, progress bar, result + timing out |

## Technologies
- **Java** (standard JDK only — **no external libraries**).
- `java.security` (hashing), `java.util.concurrent` (parallel mode), `java.nio.charset`.
- **CUDA / C** for the GPU mode, compiled separately and called from Java.
- Developed in **IntelliJ IDEA** on Windows; built to run on Linux (Ubuntu) too.

## Build & Run
*(To be filled in once the CLI exists.)*
Standard JDK — compile and run from IntelliJ or with `javac` / `java`.

## Design notes
- The engine is deliberately decoupled: candidate generation, hashing, and the
crack loop are independent pieces. Candidates are addressed by a single integer
index, so any mode (thread or GPU core) can be assigned a contiguous slice of
the search space without coordination. This is what lets one engine serve all
execution modes.