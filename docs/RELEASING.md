# Making a release

## Once: the signing key

Android accepts an update only if it is signed with the same key as the version before. **Keep a copy of the key and its
password in a safe place outside this repository.** If they are lost, nobody can update the app any more.

```bash
keytool -genkeypair -keystore ~/foldscape.keystore -alias foldscape -keyalg RSA -keysize 4096 -validity 10000
```

Then give the release workflow its copy. Each command asks for the value, so it does not end up in the shell history:

```bash
base64 -w0 ~/foldscape.keystore | gh secret set KEYSTORE_BASE64
gh secret set KEYSTORE_PASSWORD
gh secret set KEY_ALIAS
gh secret set KEY_PASSWORD
```

The alias is `foldscape`, and `KEY_PASSWORD` is the same as `KEYSTORE_PASSWORD` unless you chose another.

## Every time

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`, and push that to `main`.
2. Tag it with the same version: `git tag v1.0.0 && git push origin v1.0.0`
3. The workflow tests, builds and signs the app, and puts it into a draft on the releases page.
4. Install the APK from the draft on a phone, edit the notes, and publish.
