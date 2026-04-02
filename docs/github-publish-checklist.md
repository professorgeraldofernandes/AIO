# GitHub Publish Checklist

## Already checked in this workspace
- Source code organized by Android, desktop, protocol and shared chart runtime.
- Desktop release folder renamed to a stable name.
- Build caches and temporary folders removed.
- Root `.gitignore`, `.gitattributes` and `.editorconfig` added.
- Android signing files and keystore ignored.
- Large release binaries configured to stay out of Git history.
- Credits, changelog, versioning policy and contribution guide added.

## Before pushing publicly
- Decide the project license explicitly.
- Create the GitHub repository.
- Add the remote URL.
- Confirm whether release APKs and desktop installer should go to GitHub Releases.
- Review docs for any branding or wording you want to adjust.

## Recommended publish strategy
- Push only source code and documentation to the repository.
- Publish APKs and desktop installer through GitHub Releases.
- Keep signing keys and local passwords only on your machine.