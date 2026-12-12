def call(String ProjectName, String ImageTag, String DockerHubUser) {
    if (!(ProjectName ==~ /[a-z0-9]+(?:(?:[._]|__|-+)[a-z0-9]+)*/) || ProjectName.size() > 200) {
        error('Expected a bare lowercase Docker repository name')
    }
    if (!(ImageTag ==~ /[A-Za-z0-9_][A-Za-z0-9_.-]{0,127}/)) {
        error('Invalid Docker image tag')
    }
    if (!(DockerHubUser ==~ /[a-z0-9][a-z0-9_-]{0,62}/)) {
        error('Invalid Docker Hub namespace')
    }
    withEnv(["BUILD_IMAGE=docker.io/${DockerHubUser}/${ProjectName}:${ImageTag}"]) {
        sh 'docker build --tag "$BUILD_IMAGE" .'
    }
}
