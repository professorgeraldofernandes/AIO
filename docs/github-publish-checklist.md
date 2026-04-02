# GitHub Publish Checklist

## Already checked in this workspace
- Source code organized by Android, desktop, protocol and shared chart runtime.
- Desktop release folder renamed to a stable name.
- Build caches and temporary folders removed.
- Root `.gitignore`, `.gitattributes` and `.editorconfig` added.
- Android signing files and keystore ignored.
- Large release binaries configured to stay out of Git history.
- Credits, changelog, versioning policy and contribution guide added.
- License, NOTICE and trademark guidance added.

## Before pushing publicly
- Create the GitHub repository.
- Add the remote URL.
- Confirm whether release APKs and desktop installer should go to GitHub Releases.
- Review docs for any branding or wording you want to adjust.
- If desired, replace the local Git commit identity with your public GitHub identity before the first push.

## Recommended publish strategy
- Push only source code and documentation to the repository.
- Publish APKs and desktop installer through GitHub Releases.
- Keep signing keys and local passwords only on your machine.