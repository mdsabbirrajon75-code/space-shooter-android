# Security Policy

## Reporting a vulnerability

Do not publish credentials, API keys, private signing keys, or exploitable security details in a public issue.

Use GitHub's private vulnerability reporting feature for this repository if enabled. Otherwise, contact the repository owner privately through GitHub.

## Secret handling

- Never commit `.env`, API keys, keystores, signing passwords, or private certificates.
- Use GitHub Actions secrets for CI credentials when required.
- Rotate any credential that may have been exposed.
