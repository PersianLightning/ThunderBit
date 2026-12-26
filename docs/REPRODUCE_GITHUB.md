# Reproduce

## Verify GitHub and F-Droid Releases

GitHub and F-Droid releases of **ThunderBit** are verified the same way; only the download source of the release APK differs.

### Prerequisites

Ensure you have the following installed:
- `git` ([link](https://git-scm.com/))
- `docker` ([link](https://www.docker.com/))

### 1. Download Release and Note Version

Download the official ThunderBit APK from [GitHub Releases][githubrelease] or [F-Droid][fdroidrelease] and note the version tag (e.g. `0.9.1`).

### 2. Get the Source Code

```bash
git clone https://github.com/PersianLightning/ThunderBit $HOME/thunderbit
cd $HOME/thunderbit
git checkout v{VERSION}

# Example:
git checkout v0.9.1
```

### 3. Build the Docker Image

```bash
cd $HOME/thunderbit/reproducible-builds
docker build --platform linux/amd64 -t thunderbit-build-env .
```

### 4. Build the Release APK

```bash
cd $HOME/thunderbit
docker run --rm -v "$(pwd)":/app-src --device /dev/fuse --cap-add SYS_ADMIN thunderbit-build-env \
  bash -c "mkdir /app; disorderfs --sort-dirents=yes --reverse-dirents=no /app-src/ /app/; cd /app && gradle clean assembleRelease"
```

The unsigned release APK is written to:

```text
$HOME/thunderbit/app/build/outputs/apk/release/thunderbit-{VERSION}-release-unsigned.apk
```

### 5. Compare the Output

Extract both the newly built APK and the downloaded release APK into separate directories (`built/` and `official/`), ignore `META-INF/` signature files, and compare:

```bash
diff --brief --recursive --exclude=META-INF built/ official/
```

If `diff` prints no output, the APK matches the source code byte-for-byte.

[githubrelease]: https://github.com/PersianLightning/ThunderBit/releases
[fdroidrelease]: https://f-droid.org/packages/com.persianlightning.thunderbit/
