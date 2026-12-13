#include <cstdio>
#include <cstdlib>      // atoi, sscanf
#include <cuda_runtime.h>
#include <cstring>

#define ROTR(x, n) (((x) >> (n)) | ((x) << (32 - (n))))

#define CHECK(call) do {                                            \
    cudaError_t err = (call);                                       \
    if (err != cudaSuccess) {                                       \
        printf("CUDA error %d at line %d: %s\n",                    \
               err, __LINE__, cudaGetErrorString(err));             \
        return 1;                                                   \
    }                                                               \
} while (0)


__device__ void sha256(const char* msg, int len, unsigned char* out) {
    const unsigned int k[64] = {
        0x428a2f98,0x71374491,0xb5c0fbcf,0xe9b5dba5,0x3956c25b,0x59f111f1,0x923f82a4,0xab1c5ed5,
        0xd807aa98,0x12835b01,0x243185be,0x550c7dc3,0x72be5d74,0x80deb1fe,0x9bdc06a7,0xc19bf174,
        0xe49b69c1,0xefbe4786,0x0fc19dc6,0x240ca1cc,0x2de92c6f,0x4a7484aa,0x5cb0a9dc,0x76f988da,
        0x983e5152,0xa831c66d,0xb00327c8,0xbf597fc7,0xc6e00bf3,0xd5a79147,0x06ca6351,0x14292967,
        0x27b70a85,0x2e1b2138,0x4d2c6dfc,0x53380d13,0x650a7354,0x766a0abb,0x81c2c92e,0x92722c85,
        0xa2bfe8a1,0xa81a664b,0xc24b8b70,0xc76c51a3,0xd192e819,0xd6990624,0xf40e3585,0x106aa070,
        0x19a4c116,0x1e376c08,0x2748774c,0x34b0bcb5,0x391c0cb3,0x4ed8aa4a,0x5b9cca4f,0x682e6ff3,
        0x748f82ee,0x78a5636f,0x84c87814,0x8cc70208,0x90befffa,0xa4506ceb,0xbef9a3f7,0xc67178f2
    };
    unsigned int h[8] = {
        0x6a09e667,0xbb67ae85,0x3c6ef372,0xa54ff53a,
        0x510e527f,0x9b05688c,0x1f83d9ab,0x5be0cd19
    };

    unsigned char block[64];
    for (int i = 0; i < 64; i++) block[i] = 0;
    for (int i = 0; i < len; i++) block[i] = (unsigned char)msg[i];
    block[len] = 0x80;                          // append the '1' bit
    unsigned long long bitlen = (unsigned long long)len * 8;
    for (int i = 0; i < 8; i++)                 // length, big-endian, in last 8 bytes
        block[63 - i] = (unsigned char)(bitlen >> (8 * i));

    unsigned int w[64];
    for (int i = 0; i < 16; i++)
        w[i] = (block[i*4] << 24) | (block[i*4+1] << 16) | (block[i*4+2] << 8) | block[i*4+3];
    for (int i = 16; i < 64; i++) {
        unsigned int s0 = ROTR(w[i-15],7) ^ ROTR(w[i-15],18) ^ (w[i-15] >> 3);
        unsigned int s1 = ROTR(w[i-2],17) ^ ROTR(w[i-2],19) ^ (w[i-2] >> 10);
        w[i] = w[i-16] + s0 + w[i-7] + s1;
    }

    unsigned int a=h[0],b=h[1],c=h[2],d=h[3],e=h[4],f=h[5],g=h[6],hh=h[7];
    for (int i = 0; i < 64; i++) {
        unsigned int S1 = ROTR(e,6) ^ ROTR(e,11) ^ ROTR(e,25);
        unsigned int ch = (e & f) ^ ((~e) & g);
        unsigned int t1 = hh + S1 + ch + k[i] + w[i];
        unsigned int S0 = ROTR(a,2) ^ ROTR(a,13) ^ ROTR(a,22);
        unsigned int maj = (a & b) ^ (a & c) ^ (b & c);
        unsigned int t2 = S0 + maj;
        hh=g; g=f; f=e; e=d+t1; d=c; c=b; b=a; a=t1+t2;
    }
    h[0]+=a; h[1]+=b; h[2]+=c; h[3]+=d; h[4]+=e; h[5]+=f; h[6]+=g; h[7]+=hh;

    for (int i = 0; i < 8; i++) {               // digest out, big-endian
        out[i*4]   = (unsigned char)(h[i] >> 24);
        out[i*4+1] = (unsigned char)(h[i] >> 16);
        out[i*4+2] = (unsigned char)(h[i] >> 8);
        out[i*4+3] = (unsigned char)(h[i]);
    }
}

// Single-block MD5 — valid for messages up to 55 bytes, which covers
// every password candidate we'll ever generate. No multi-block loop needed.
__device__ void md5(const unsigned char* msg, int len, unsigned char out[16]) {
    const unsigned int k[64] = {
        0xd76aa478,0xe8c7b756,0x242070db,0xc1bdceee,0xf57c0faf,0x4787c62a,0xa8304613,0xfd469501,
        0x698098d8,0x8b44f7af,0xffff5bb1,0x895cd7be,0x6b901122,0xfd987193,0xa679438e,0x49b40821,
        0xf61e2562,0xc040b340,0x265e5a51,0xe9b6c7aa,0xd62f105d,0x02441453,0xd8a1e681,0xe7d3fbc8,
        0x21e1cde6,0xc33707d6,0xf4d50d87,0x455a14ed,0xa9e3e905,0xfcefa3f8,0x676f02d9,0x8d2a4c8a,
        0xfffa3942,0x8771f681,0x6d9d6122,0xfde5380c,0xa4beea44,0x4bdecfa9,0xf6bb4b60,0xbebfbc70,
        0x289b7ec6,0xeaa127fa,0xd4ef3085,0x04881d05,0xd9d4d039,0xe6db99e5,0x1fa27cf8,0xc4ac5665,
        0xf4292244,0x432aff97,0xab9423a7,0xfc93a039,0x655b59c3,0x8f0ccc92,0xffeff47d,0x85845dd1,
        0x6fa87e4f,0xfe2ce6e0,0xa3014314,0x4e0811a1,0xf7537e82,0xbd3af235,0x2ad7d2bb,0xeb86d391
    };
    const int r[64] = {
        7,12,17,22,7,12,17,22,7,12,17,22,7,12,17,22,
        5,9,14,20,5,9,14,20,5,9,14,20,5,9,14,20,
        4,11,16,23,4,11,16,23,4,11,16,23,4,11,16,23,
        6,10,15,21,6,10,15,21,6,10,15,21,6,10,15,21
    };

    unsigned char block[64];
    for (int i = 0; i < 64; i++) block[i] = 0;
    for (int i = 0; i < len; i++) block[i] = msg[i];
    block[len] = 0x80;                                   // append the '1' bit
    unsigned long long bitlen = (unsigned long long)len * 8;
    for (int i = 0; i < 8; i++)                          // 64-bit length, little-endian
        block[56 + i] = (unsigned char)((bitlen >> (8 * i)) & 0xff);

    unsigned int w[16];
    for (int i = 0; i < 16; i++)
        w[i] =  (unsigned int)block[i*4]
             | ((unsigned int)block[i*4+1] << 8)
             | ((unsigned int)block[i*4+2] << 16)
             | ((unsigned int)block[i*4+3] << 24);

    unsigned int a = 0x67452301, b = 0xefcdab89, c = 0x98badcfe, d = 0x10325476;
    unsigned int A = a, B = b, C = c, D = d;
    for (int i = 0; i < 64; i++) {
        unsigned int f; int g;
        if      (i < 16) { f = (B & C) | (~B & D);  g = i; }
        else if (i < 32) { f = (D & B) | (~D & C);  g = (5*i + 1) & 15; }
        else if (i < 48) { f = B ^ C ^ D;           g = (3*i + 5) & 15; }
        else             { f = C ^ (B | ~D);        g = (7*i) & 15; }

        unsigned int x = A + f + k[i] + w[g];
        unsigned int rot = (x << r[i]) | (x >> (32 - r[i]));
        A = D; D = C; C = B;
        B = B + rot;
    }
    a += A; b += B; c += C; d += D;

    unsigned int h[4] = { a, b, c, d };
    for (int i = 0; i < 4; i++) {
        out[i*4]   = (unsigned char)( h[i]        & 0xff);
        out[i*4+1] = (unsigned char)((h[i] >> 8)  & 0xff);
        out[i*4+2] = (unsigned char)((h[i] >> 16) & 0xff);
        out[i*4+3] = (unsigned char)((h[i] >> 24) & 0xff);
    }
}

__device__ int indexToCandidate(unsigned long long index, const char* charset,
                                int n, char* out) {
    // 1) Find the length block: peel off n, n^2, n^3, ... until index fits.
    int len = 1;
    unsigned long long block = n;              // n^1 candidates of length 1
    while (index >= block) {
        index -= block;
        len++;
        block *= n;                            // n^len candidates of length `len`
    }
    // 2) `index` is now the offset within the length-`len` block.
    //    Convert it to base-n digits (least significant = rightmost char).
    for (int pos = len - 1; pos >= 0; pos--) {
        out[pos] = charset[index % n];
        index /= n;
    }
    out[len] = '\0';                           // null-terminate so host can print
    return len;
}

// Each thread walks a STRIDED slice of the index space — the GPU twin of your
// CPU engine's strided workers. gid = this thread's global id; stride = total
// thread count. Thread i covers indices i, i+stride, i+2*stride, ...
__global__ void crackKernel(const unsigned char* target, int digestLen, int algo,
                            const char* charset, int n, unsigned long long totalSpace,
                            int* found, char* foundOut, unsigned long long* attempts) {
    unsigned long long stride = (unsigned long long)gridDim.x * blockDim.x;
    unsigned long long start  = (unsigned long long)blockIdx.x * blockDim.x + threadIdx.x;

    char candidate[32];
    unsigned char digest[32];
    unsigned long long localCount = 0;            // per-thread tally (your CPU pattern)

    for (unsigned long long idx = start; idx < totalSpace; idx += stride) {
        if (*(volatile int*)found) break;     // volatile read: re-fetch from memory every iteration

        int len = indexToCandidate(idx, charset, n, candidate);
        if (algo == 0) md5((const unsigned char*)candidate, len, digest);
        else           sha256(candidate, len, digest);

        localCount++;

        bool match = true;
        for (int i = 0; i < digestLen; i++)
            if (digest[i] != target[i]) { match = false; break; }
        if (match) {
            if (atomicCAS(found, 0, 1) == 0)
                for (int i = 0; i <= len; i++) foundOut[i] = candidate[i];
            break;
        }
    }
    atomicAdd(attempts, localCount);              // one flush per thread, every exit path
}

int main(int argc, char** argv) {
    if (argc < 5) { printf("usage: crack <MD5|SHA256> <hashHex> <charset> <maxLen>\n"); return 1; }

    int algo, digestLen;
    if      (strcmp(argv[1], "MD5")    == 0) { algo = 0; digestLen = 16; }
    else if (strcmp(argv[1], "SHA256") == 0) { algo = 1; digestLen = 32; }
    else { printf("ERROR unknown algorithm\n"); return 1; }

    unsigned char target[32];
    for (int i = 0; i < digestLen; i++) {
        unsigned int b; sscanf(argv[2] + 2 * i, "%2x", &b); target[i] = (unsigned char)b;
    }

    const char* hostCharset = argv[3];
    int n = (int)strlen(hostCharset);
    int maxLen = atoi(argv[4]);

    unsigned long long totalSpace = 0, p = 1;
    for (int L = 1; L <= maxLen; L++) {
        if (p > ULLONG_MAX / n) { printf("ERROR search space exceeds 64-bit range\n"); return 1; }
        p *= n;
        if (totalSpace > ULLONG_MAX - p) { printf("ERROR search space exceeds 64-bit range\n"); return 1; }
        totalSpace += p;
    }

    unsigned char* devTarget; char* devCharset; int* devFound; char* devFoundOut;
    unsigned long long* devAttempts;
    CHECK(cudaMalloc(&devTarget, digestLen));
    CHECK(cudaMalloc(&devCharset, n));
    CHECK(cudaMalloc(&devFound, sizeof(int)));
    CHECK(cudaMalloc(&devFoundOut, 32));
    CHECK(cudaMalloc(&devAttempts, sizeof(unsigned long long)));
    CHECK(cudaMemcpy(devTarget, target, digestLen, cudaMemcpyHostToDevice));
    CHECK(cudaMemcpy(devCharset, hostCharset, n, cudaMemcpyHostToDevice));
    CHECK(cudaMemset(devFound, 0, sizeof(int)));
    CHECK(cudaMemset(devAttempts, 0, sizeof(unsigned long long)));

    int threadsPerBlock = 256;

    int dev;
    cudaGetDevice(&dev);
    cudaDeviceProp prop;
    cudaGetDeviceProperties(&prop, dev);

    int blocksPerSM = 0;
    cudaOccupancyMaxActiveBlocksPerMultiprocessor(&blocksPerSM, crackKernel, threadsPerBlock, 0);
    int blocks = prop.multiProcessorCount * blocksPerSM;   // fill the device — all blocks resident

    crackKernel<<<blocks, threadsPerBlock>>>(devTarget, digestLen, algo, devCharset, n,
                                             totalSpace, devFound, devFoundOut, devAttempts);
    CHECK(cudaGetLastError());
    CHECK(cudaDeviceSynchronize());

    int found; char foundOut[32]; unsigned long long attempts;
    CHECK(cudaMemcpy(&found, devFound, sizeof(int), cudaMemcpyDeviceToHost));
    CHECK(cudaMemcpy(foundOut, devFoundOut, 32, cudaMemcpyDeviceToHost));
    CHECK(cudaMemcpy(&attempts, devAttempts, sizeof(unsigned long long), cudaMemcpyDeviceToHost));

    if (found) printf("FOUND %s %llu\n", foundOut, attempts);
    else       printf("NOTFOUND %llu\n", attempts);

    cudaFree(devTarget); cudaFree(devCharset); cudaFree(devFound);
    cudaFree(devFoundOut); cudaFree(devAttempts);
    return 0;
}