# Jenkins Shared Library

![Jenkins](https://img.shields.io/badge/Jenkins-Pipeline-D24939?logo=jenkins&logoColor=white) ![Groovy](https://img.shields.io/badge/Groovy-Shared%20Library-4298B8?logo=apachegroovy&logoColor=white) ![Docker](https://img.shields.io/badge/Docker-Build%20%26%20Publish-2496ED?logo=docker&logoColor=white)

Reusable Jenkins Pipeline steps for checking out application source from Git, building Docker images, and publishing them to Docker Hub. The library centralizes these operations in callable Groovy globals so Jenkinsfiles can share them.

## Technology stack

Jenkins Pipeline, Groovy, Git, Docker CLI and engine, and Docker Hub.

## Repository structure

```text
.
├── README.md
└── vars/
    ├── clone.groovy
    ├── docker_build.groovy
    ├── docker_push.groovy
    └── hello.groovy
```

Each file in `vars/` implements a `call` method. Jenkins exposes the file name without the extension as a Pipeline global.

## Shared library functions

| Function | Behavior |
| --- | --- |
| `clone(String url, String branch)` | Calls the Jenkins `git` step with the repository URL and branch. The wrapper takes no credential ID. |
| `docker_build(String ProjectName, String ImageTag, String DockerHubUser)` | Runs a Docker build with the workspace as its context and tags the image `DockerHubUser/ProjectName:ImageTag`. |
| `docker_push(Map config = [:])` | Requires `imageName`. Defaults `imageTag` to `latest` and `credentials` to `DockerHubCred`. Logs in with a Jenkins username/password credential, retags the local `imageName:imageTag`, and pushes to the bound username’s Docker Hub namespace. |
| `hello()` | Writes `Hello Dosto` to the build log. |

## Prerequisites

- Jenkins with Pipeline and Shared Libraries support, plus the Git and Credentials Binding plugins.
- A Linux agent with Git, a shell, and the Docker CLI and engine. Build and publish must use the same Docker engine because the image is passed by its local tag.
- An application Git repository accessible to Jenkins with a Dockerfile at its root.
- A Docker Hub repository and a credential with permission to push to it.

## Configure Jenkins

### Global Pipeline Library

1. Open **Manage Jenkins → System** and add a global Pipeline library named `jenkins-shared-library`. Prefer the untrusted configuration if available. A trusted library can run outside the Groovy sandbox, so restrict write access if you configure it as trusted.
2. Set the default version to `main`, select **Modern SCM → Git**, and use `https://github.com/nizam-41/Jenkin-shared-libraries.git`.
3. Leave implicit loading off for the explicit `@Library` example below. For reproducible builds, consider configuring a reviewed tag or immutable commit as the default.

### Docker Hub credentials

1. Add a Jenkins **Username with password** credential in a store the job can access.
2. Set the username to your Docker Hub username and the password field to a scoped Docker Hub access token with push permission. Set the ID to `DockerHubCred`.
3. To use another Jenkins credential ID, pass it as `credentials` to `docker_push`. Keep the token out of the Jenkinsfile and repository.

## Example Jenkinsfile

Replace the example application URL and Docker Hub namespace. Choose a Jenkins agent label configured in your instance, and use a writable Docker Hub destination. This example was checked against the Groovy source and has not been run on Jenkins.

```groovy
@Library('jenkins-shared-library') _

pipeline {
    agent { label 'linux-docker' }
    options { skipDefaultCheckout() }

    stages {
        stage('Checkout') {
            steps {
                hello()
                clone('https://github.com/example-org/demo-app.git', 'main')
            }
        }
        stage('Build') {
            steps {
                docker_build('demo-app', '1.0.0', 'example-docker-user')
            }
        }
        stage('Publish') {
            steps {
                // Provide the local tag expected by docker_push.
                sh 'docker tag example-docker-user/demo-app:1.0.0 demo-app:1.0.0'
                docker_push(imageName: 'demo-app',
                            imageTag: '1.0.0',
                            credentials: 'DockerHubCred')
            }
        }
    }
}
```

## Docker build and publishing workflow

```text
Git checkout → Docker build → Add unqualified local tag → Docker Hub login → Retag and push
```

The build step produces `example-docker-user/demo-app:1.0.0`. The explicit tag command also creates `demo-app:1.0.0`, which is the source tag the push function expects. The push destination is `<credential-username>/demo-app:1.0.0`. Use the same version throughout and pass the bare repository name as `imageName`. A namespaced `imageName` would also be prefixed with the credential username by the push step.

## Security considerations

- The current push function uses `withCredentials` and `--password-stdin`, but interpolates the bound credentials into a Groovy double-quoted shell string. The expanded command can contain the token before the shell runs, and shell metacharacters in credentials can affect parsing. Log masking is not a substitute for avoiding interpolation.
- Before production use, use a single-quoted Groovy shell string and let the shell expand quoted credential environment variables. Prefer `printf` over `echo` to pass the token to standard input, and disable shell tracing around authentication.
- Treat image names, tags, and namespaces as trusted inputs. The current code interpolates them into shell commands without validation. Use scoped credentials and isolated agents, and avoid sharing Docker login state between unrelated jobs.

## Known limitations

- Build and push use different local tag conventions and need the additional tag shown above.
- The build step assumes a root Dockerfile. The push step targets Docker Hub and derives the destination namespace from the credential username.
- The checkout wrapper cannot specify a Git credential ID. The library includes no automated tests, image scanning, deployment, or Docker login cleanup.

## Future improvements

- Use one image reference convention for build and push, and validate names, tags, and namespaces.
- Harden credential handling and isolate or clean up Docker authentication state.
- Add automated Groovy step tests and a smoke pipeline that publishes to a disposable Docker Hub repository.

## Author

**Nizamuddin SK** · [LinkedIn](https://www.linkedin.com/in/nizam-2m/)

## References

- [Jenkins Shared Libraries](https://www.jenkins.io/doc/book/pipeline/shared-libraries/)
- [Jenkins Credentials Binding](https://www.jenkins.io/doc/pipeline/steps/credentials-binding/)
