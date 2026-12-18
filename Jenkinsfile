pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '20'))
        timeout(time: 30, unit: 'MINUTES')
    }

    environment {
        APP_NAME          = 'sample-app'
        APP_DIR           = 'app'
        DOCKERHUB_CREDS   = 'dockerhub-creds'
        GIT_CREDS         = 'github-creds'
    }

    stages {
        stage('Prepare') {
            steps {
                script {
                    def sha = sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()
                    env.IMAGE_TAG = "${env.BUILD_NUMBER}-${sha}"
                    env.IS_MAIN = (env.BRANCH_NAME == 'main' || env.GIT_BRANCH == 'origin/main').toString()
                    env.SKIP_CI = sh(script: 'git log -1 --pretty=%B', returnStdout: true).contains('[skip ci]').toString()
                }
            }
        }

        stage('CI') {
            when { expression { env.SKIP_CI != 'true' } }
            stages {
                stage('Build jar') {
                    agent {
                        docker {
                            image 'maven:3.9-eclipse-temurin-21'
                            reuseNode true
                        }
                    }
                    steps {
                        dir(env.APP_DIR) {
                            sh 'mvn -B -ntp -Dmaven.repo.local=$WORKSPACE/.m2 -DskipTests package'
                        }
                    }
                }

                stage('Test') {
                    agent {
                        docker {
                            image 'maven:3.9-eclipse-temurin-21'
                            reuseNode true
                        }
                    }
                    steps {
                        dir(env.APP_DIR) {
                            sh 'mvn -B -ntp -Dmaven.repo.local=$WORKSPACE/.m2 test'
                        }
                    }
                    post {
                        always {
                            junit testResults: "${env.APP_DIR}/target/surefire-reports/*.xml", allowEmptyResults: false
                        }
                        success {
                            archiveArtifacts artifacts: "${env.APP_DIR}/target/${env.APP_NAME}.jar", fingerprint: true
                        }
                    }
                }

                stage('Docker build & push') {
                    steps {
                        withCredentials([usernamePassword(credentialsId: env.DOCKERHUB_CREDS,
                                                          usernameVariable: 'DOCKER_USER',
                                                          passwordVariable: 'DOCKER_PASS')]) {
                            script {
                                env.IMAGE_REPO = "docker.io/${DOCKER_USER}/${env.APP_NAME}"
                            }
                            sh '''
                                echo "$DOCKER_PASS" | docker login -u "$DOCKER_USER" --password-stdin
                                docker build \
                                    --build-arg APP_VERSION="$IMAGE_TAG" \
                                    -t "$IMAGE_REPO:$IMAGE_TAG" \
                                    "$APP_DIR"
                                docker push "$IMAGE_REPO:$IMAGE_TAG"
                                if [ "$IS_MAIN" = "true" ]; then
                                    docker tag "$IMAGE_REPO:$IMAGE_TAG" "$IMAGE_REPO:latest"
                                    docker push "$IMAGE_REPO:latest"
                                fi
                            '''
                        }
                    }
                    post {
                        always {
                            sh '''
                                docker logout || true
                                docker rmi "$IMAGE_REPO:$IMAGE_TAG" "$IMAGE_REPO:latest" 2>/dev/null || true
                            '''
                        }
                    }
                }

                stage('Update manifests') {
                    when { expression { env.IS_MAIN == 'true' } }
                    steps {
                        withCredentials([usernamePassword(credentialsId: env.GIT_CREDS,
                                                          usernameVariable: 'GIT_USER',
                                                          passwordVariable: 'GIT_TOKEN')]) {
                            sh '''
                                git config user.name "jenkins"
                                git config user.email "jenkins@users.noreply.github.com"
                                CREDS='!f() { echo "username=$GIT_USER"; echo "password=$GIT_TOKEN"; }; f'

                                git -c credential.helper="$CREDS" fetch origin main
                                git checkout -B main origin/main

                                sed -i \
                                    -e "s|^\\(\\s*newName:\\).*|\\1 $IMAGE_REPO|" \
                                    -e "s|^\\(\\s*newTag:\\).*|\\1 \\"$IMAGE_TAG\\"|" \
                                    k8s/kustomization.yaml

                                git add k8s/kustomization.yaml
                                git commit -m "deploy: $APP_NAME $IMAGE_TAG [skip ci]"
                                git -c credential.helper="$CREDS" push origin main
                            '''
                        }
                    }
                }
            }
        }
    }

    post {
        cleanup {
            cleanWs(deleteDirs: true, patterns: [[pattern: '.m2/**', type: 'EXCLUDE']])
        }
    }
}
