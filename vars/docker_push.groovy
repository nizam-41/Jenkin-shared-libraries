def call(Map config = [:]) {
    def name = config.imageName
    def tag = config.imageTag == null ? 'latest' : config.imageTag
    if (!(name instanceof CharSequence) || !(name ==~ /[a-z0-9]+(?:(?:[._]|__|-+)[a-z0-9]+)*/) || name.size() > 200) {
        error('Expected a bare lowercase Docker repository name')
    }
    if (!(tag instanceof CharSequence) || !(tag ==~ /[A-Za-z0-9_][A-Za-z0-9_.-]{0,127}/)) {
        error('Invalid Docker image tag')
    }
    def namespace = config.sourceNamespace
    if (namespace != null && (!(namespace instanceof CharSequence) || !(namespace ==~ /[a-z0-9][a-z0-9_-]{0,62}/))) {
        error('Invalid Docker source namespace')
    }

    withEnv(["IMAGE_NAME=${name}", "IMAGE_TAG=${tag}", "SOURCE_NAMESPACE=${namespace ?: ''}"]) {
        withCredentials([usernamePassword(
            credentialsId: config.credentials ?: 'DockerHubCred',
            usernameVariable: 'DOCKERHUB_USER',
            passwordVariable: 'DOCKERHUB_TOKEN'
        )]) {
            sh '''
                set +x
                set -eu
                case "$DOCKERHUB_USER" in
                    ''|[!a-z0-9]*|*[!a-z0-9_-]*) exit 2 ;;
                esac
                test "${#DOCKERHUB_USER}" -le 63
                destination="docker.io/$DOCKERHUB_USER/$IMAGE_NAME:$IMAGE_TAG"
                if [ -n "$SOURCE_NAMESPACE" ]; then
                    source="$SOURCE_NAMESPACE/$IMAGE_NAME:$IMAGE_TAG"
                elif docker image inspect "$destination" >/dev/null 2>&1; then
                    source="$destination"
                else
                    source="$IMAGE_NAME:$IMAGE_TAG"
                fi
                docker image inspect "$source" >/dev/null
                if [ "$source" != "$destination" ]; then
                    docker tag "$source" "$destination"
                fi

                umask 077
                DOCKER_CONFIG=$(mktemp -d)
                export DOCKER_CONFIG
                trap 'rm -rf -- "$DOCKER_CONFIG"' EXIT
                trap 'exit 1' HUP INT TERM
                printf '%s\\n' "$DOCKERHUB_TOKEN" | docker login docker.io --username "$DOCKERHUB_USER" --password-stdin
                unset DOCKERHUB_TOKEN
                docker push "$destination"
            '''
        }
    }
}
