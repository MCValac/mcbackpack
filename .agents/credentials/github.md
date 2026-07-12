# Credentials & Security

The build resolves GitHub credentials from the standard CI environment variables only.
Both publishing to GitHub Packages and consuming private packages (such as the MCIdentity
soft dependency) read the same two variables.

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
building or publishing locally, export them yourself. The token needs the `read:packages`
scope to resolve dependencies and `write:packages` to publish.
