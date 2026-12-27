# Release signing

Official releases are signed with a key used only for Cinema Home releases. It is never stored in
the repository. Its certificate SHA-256 fingerprint is
`85d3778595da7a87f7a8ee7d4508dcc27aca9e6fa296766f8eaef9db7f266de9`. To check a download:

```bash
apksigner verify --print-certs cinema-home-1.1.apk
```

## For the maintainer
1. Create the key once. You are asked for a password; it is not saved anywhere.

```bash
sh tools/create-release-key.sh
```
2. Back up `~/.cinema-home-signing/release.keystore` and the password, separately, somewhere private
   and encrypted. Losing either means users must uninstall to update.
3. For each release, build and sign:

```bash
sh tools/sign-release.sh
```
The result and its checksum are written to `dist/release/`. The script refuses a debug key.

## Self-built copies
A build you make yourself is signed with your debug key. Android will not update it with an official
release, or the reverse, without uninstalling first, which removes the layout and imported photos.
