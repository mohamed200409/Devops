pipeline {
    agent any
    triggers {
        githubPush()
    }
    options {
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
        timeout(time: 30, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '15'))
    }
    environment {
        DOCKER_IMAGE = 'mohamedlaidmansour/gestion-projets-backend'
        DOCKER_CONFIG = "${WORKSPACE}/.docker-ci"
    }
    stages {
        stage('Checkout') {
            steps {
                checkout scm
                script {
                    env.IMAGE_TAG = "${env.BUILD_NUMBER}-${sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()}"
                }
            }
        }
        stage('Build') {
            steps {
                dir('backend') { sh 'mvn -B -ntp clean package -DskipTests' }
            }
        }
        stage('Tests') {
            steps {
                dir('backend') { sh 'mvn -B -ntp test' }
            }
            post {
                always { junit testResults: 'backend/target/surefire-reports/*.xml' }
            }
        }
        stage('Docker Build') {
            steps {
                sh 'docker build --label org.opencontainers.image.revision=$(git rev-parse HEAD) -t "$DOCKER_IMAGE:$IMAGE_TAG" -t "$DOCKER_IMAGE:latest" .'
                archiveArtifacts artifacts: 'backend/target/backend-1.0.0.jar', fingerprint: true
            }
        }
        stage('Docker Push') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub-credentials', usernameVariable: 'DOCKERHUB_USERNAME', passwordVariable: 'DOCKERHUB_PASSWORD')]) {
                    sh '''
                        set +x
                        mkdir -p "$DOCKER_CONFIG"
                        chmod 700 "$DOCKER_CONFIG"
                        printf '%s' "$DOCKERHUB_PASSWORD" | docker login --username "$DOCKERHUB_USERNAME" --password-stdin
                        docker push "$DOCKER_IMAGE:$IMAGE_TAG"
                        docker push "$DOCKER_IMAGE:latest"
                    '''
                }
            }
        }
    }
    post {
        always {
            sh '''
                if [ -d "$DOCKER_CONFIG" ]; then
                    docker logout || true
                    rm -rf -- "$DOCKER_CONFIG"
                fi
            '''
        }
        success { echo "Image publiee : ${env.DOCKER_IMAGE}:${env.IMAGE_TAG}" }
    }
}
