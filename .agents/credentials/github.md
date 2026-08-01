# Credentials & Security

Publishing to GitHub Packages resolves credentials from the standard CI environment variables
only.

Building requires no credentials. Do NOT add an authenticated repository for dependency
resolution: soft dependencies on other plugins (such as MCIdentity) are bound reflectively at
runtime through the target plugin's own classloader, never declared as `compileOnly`
coordinates. That keeps a clean checkout buildable without a token.

### Credential Structure

#### Username
```groovy
USERNAME = System.getenv('GITHUB_ACTOR')
```

#### Password / Token
```groovy
PASSWORD = System.getenv('GITHUB_TOKEN')
```

`GITHUB_ACTOR` and `GITHUB_TOKEN` are provided automatically inside GitHub Actions. When
publishing locally, export them yourself. The token needs the `write:packages` scope.
