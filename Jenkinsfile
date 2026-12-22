// Builds every branch; publishes from main only. Setup: docs/jenkins.md
pipeline {
    agent any

    options {
        buildDiscarder(logRotator(numToKeepStr: '20'))
        disableConcurrentBuilds()
        timeout(time: 1, unit: 'HOURS')
    }

    stages {
        stage('Validate specs') {
            steps {
                sh 'npx --yes @fission-ai/openspec@2.4.1 validate --all --strict'
            }
        }

        stage('Build') {
            steps {
                // "clean" so that the test reports are new even when Gradle takes the results from its cache
                sh './gradlew clean build --console=plain'
            }
            post {
                always {
                    junit testResults: '**/build/test-results/test/*.xml', allowEmptyResults: true
                }
            }
        }

        stage('Publish') {
            when {
                branch 'main'
                expression { env.TOOLKIT_PUBLISH_URL }
            }
            steps {
                withCredentials([usernamePassword(
                        credentialsId: 'toolkit-repository',
                        usernameVariable: 'ORG_GRADLE_PROJECT_toolkitRepositoryUsername',
                        passwordVariable: 'ORG_GRADLE_PROJECT_toolkitRepositoryPassword')]) {
                    sh './gradlew publish -PtoolkitPublishUrl="$TOOLKIT_PUBLISH_URL" --console=plain'
                }
            }
        }
    }
}
