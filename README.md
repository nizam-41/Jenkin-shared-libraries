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
| `docker_push(Map config = [:])` | Publishes a local image to Docker Hub. Requires `imageName`. `imageTag` defaults to `latest` and `credentials` defaults to `DockerHubCred`. Set `sourceNamespace` for images built under a different namespace. |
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
                docker_push(imageName: 'demo-app',
                            imageTag: '1.0.0',
                            credentials: 'DockerHubCred',
                            sourceNamespace: 'example-docker-user')
            }
        }
    }
}
```

## Docker build and publishing workflow

```text
Git checkout → Docker build → Select local image → Docker Hub login → Tag if needed → Push
```

The build tags the image as `docker.io/<namespace>/<name>:<tag>`. If the build namespace matches the Docker Hub credential username, omit `sourceNamespace`. Push requires the exact namespaced local image and fails before authentication if it is absent. Use a unique build tag and an isolated Docker engine to avoid reusing an existing image. Set `sourceNamespace` explicitly when those namespaces differ. Build and push must use the same Docker engine.

## Security considerations

- The push step uses Jenkins Credentials Binding, quoted shell expansion, and Docker's `--password-stdin`. Shell tracing is disabled before credentials are expanded.
- Docker authentication uses a temporary configuration directory that is cleaned up when the shell exits. Use isolated agents and a scoped Docker Hub token.
- Image names must be bare lowercase repository names. Tags must be 1–128 characters and follow Docker's tag syntax.

## Known limitations

- Use a dedicated Linux agent with a locally configured Docker engine. Push uses a fresh Docker CLI configuration and therefore cannot rely on a custom context stored in the default Docker config directory.
- The checkout wrapper does not take a Git credential ID. The library does not include image scanning or deployment.
- The Jenkinsfile is an example. Validate it on your Jenkins agent before publishing an image.

## Author

**Nizamuddin SK** · [LinkedIn](https://www.linkedin.com/in/nizam-2m/)

## References

- [Jenkins Shared Libraries](https://www.jenkins.io/doc/book/pipeline/shared-libraries/)
- [Jenkins Credentials Binding](https://www.jenkins.io/doc/pipeline/steps/credentials-binding/)
