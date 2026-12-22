pipeline {
  agent any

  environment {
    NODE_HOME = tool 'NodeJS'
    PATH = "${NODE_HOME}/bin:${env.PATH}"
  }

  stages {
    stage('Detect Changes') {
      steps {
        script {
        //   if (!env.GIT_PREVIOUS_COMMIT) {
        //     env.CHANGED_SERVICES = [
        //       'api-gateway',
        //       'media-service',
        //       'payment-service',
        //       'travel-service',
        //       'user-service'
        //     ].join(' ')

        //     env.FRONTEND_CHANGED = 'frontend'
        // } else {
        //     def changedFiles = sh(
        //     script: "git diff --name-only ${env.GIT_PREVIOUS_COMMIT} ${env.GIT_COMMIT}",
        //     returnStdout: true
        //     ).trim()

        //     def services = [] as Set
        //     env.FRONTEND_CHANGED = ''

        //     changedFiles.split('\n').each { file ->
        //       def backendSvc = file =~ /^backend\/([a-z0-9-]+)\//

        //       if (backendSvc) {
        //         services << backendSvc[0][1]
        //       }

        //       if (file.startsWith('frontend/')) {
        //         env.FRONTEND_CHANGED = 'frontend'
        //       }
        //     }

        //     env.CHANGED_SERVICES = services.join(' ')
        //   }

          env.CHANGED_SERVICES = [
              'api-gateway',
              'media-service',
              'payment-service',
              'travel-service',
              'user-service',
              'search-service',
              'report-service',
              'booking-service',
              'feedback-service',
              'recommendation-service',
              'discovery-service'
            ].join(' ')

          // env.CHANGED_SERVICES = ''
          env.FRONTEND_CHANGED = 'frontend'
        }
      }
    }

    stage('Build and test backend services') {
      when { expression { return env.CHANGED_SERVICES?.trim() } }

      steps {
        sh "./scripts/build_and_test_backend_services.sh ${CHANGED_SERVICES}"
      }
    }

    stage('Build and test frontend') {
      when { expression { return env.FRONTEND_CHANGED?.trim() } }

      steps {
        // Git ignores environment.ts, so we create it from the .env file
        withCredentials([file(credentialsId: 'TRAVEL-ENV', variable: 'env_file')]) {
          sh './scripts/create_frontend_environment.sh "$env_file"'
        }
        sh './scripts/build_and_test_frontend.sh'
      }
    }

    stage('SonarQube Analysis & Quality Gate - backend') {
      when { expression { return env.CHANGED_SERVICES?.trim() } }

      steps {
        withCredentials([string(credentialsId: 'sonarqube-token', variable: 'SONAR_TOKEN')]) {
          script {
            def services = env.CHANGED_SERVICES.split(' ')
            for (svc in services) {
              dir('backend/' + svc) {
                withSonarQubeEnv('sonar-server') {
                  sh """
                    ./mvnw org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \
                        -Dsonar.projectKey=${svc} \
                        -Dsonar.projectName=${svc} \
                        -Dsonar.host.url=http://sonarqube:9000 \
                        -Dsonar.token=\$SONAR_TOKEN
                    """
                }
                timeout(time: 5, unit: 'MINUTES') {
                  waitForQualityGate abortPipeline: true
                }
              }
            }
          }
        }
      }
    }

    stage('SonarQube Analysis & Quality Gate - frontend') {
      when { expression { return env.FRONTEND_CHANGED?.trim() } }

      steps {
        withCredentials([string(credentialsId: 'sonarqube-token', variable: 'SONAR_TOKEN')]) {
          script {
            dir('frontend') {
              def scannerHome = tool 'sonarscan'
                withSonarQubeEnv('sonar-server') {
                sh "${scannerHome}/bin/sonar-scanner -Dsonar.projectKey=frontend -Dsonar.projectName=frontend -Dsonar.javascript.lcov.reportPaths=coverage/frontend/lcov.info"
                }
              timeout(time: 5, unit: 'MINUTES') {
                waitForQualityGate abortPipeline: true
              }
            }
          }
        }
      }
    }

    stage('Deploy - backend') {
      when {
        allOf {
            expression { return env.CHANGED_SERVICES?.trim() }
            not {
                changeRequest()
            }
        }
      }

      steps {
        withCredentials([
          file(credentialsId: 'TRAVEL-ENV', variable: 'env_file'),
        ]) {
          sh '''
            rm -f .env
            cp $env_file .env
          '''
          script {
            try {
              sh '''
                ./scripts/deploy.sh ${CHANGED_SERVICES}
              '''
            } catch (err) {
              if (!env.GIT_PREVIOUS_SUCCESSFUL_COMMIT) {
                error 'Deploy failed and no previous successful commit exists to roll back to. Manual intervention required.'
              }

              echo "Deploy failed — rolling back to ${env.GIT_PREVIOUS_SUCCESSFUL_COMMIT}"

              sh '''
                git checkout ${GIT_PREVIOUS_SUCCESSFUL_COMMIT}
                ./scripts/build_and_test_backend_services.sh ${CHANGED_SERVICES}
                ./scripts/deploy.sh ${CHANGED_SERVICES}
              '''

              error "Deployment failed, rolled back to previous successful commit ${env.GIT_PREVIOUS_SUCCESSFUL_COMMIT}"
            }
          }
        }
        echo "Deployed: ${env.CHANGED_SERVICES}"
      }
    }

    stage('Deploy - frontend') {
      when {
        allOf {
            expression { return env.FRONTEND_CHANGED?.trim() }
            not {
                changeRequest()
            }
        }
      }

      steps {
        withCredentials([
          file(credentialsId: 'SERVER-CERT', variable: 'ssl_cert'),
          file(credentialsId: 'SERVER-KEY', variable: 'ssl_key'),
        ]) {
          sh '''
            rm -rf frontend/certs
            mkdir frontend/certs
            cp "$ssl_cert" frontend/certs/server.crt
            cp "$ssl_key" frontend/certs/server.key
          '''

          script {
            try {
              sh '''
                docker compose down ${FRONTEND_CHANGED}
                ./scripts/deploy.sh ${FRONTEND_CHANGED}
              '''
            } catch (err) {
              if (!env.GIT_PREVIOUS_SUCCESSFUL_COMMIT) {
                error 'Deploy failed and no previous successful commit exists to roll back to. Manual intervention required.'
              }

              echo "Deploy failed — rolling back to ${env.GIT_PREVIOUS_SUCCESSFUL_COMMIT}"

              sh '''
                git checkout ${GIT_PREVIOUS_SUCCESSFUL_COMMIT}
                ./scripts/build_and_test_frontend.sh
                ./scripts/deploy.sh ${FRONTEND_CHANGED}
              '''

              error "Deployment failed, rolled back to previous successful commit ${env.GIT_PREVIOUS_SUCCESSFUL_COMMIT}"
            }
          }
        }
        echo "Deployed: ${env.FRONTEND_CHANGED}"
      }
    }

    // runs after each deployment, it creates test users and travels in the deployed app
    stage('End-to-end tests') {
      when {
        not {
            changeRequest()
        }
      }

      steps {
        // the services need about 1 minute to register in Eureka
        sleep time: 60, unit: 'SECONDS'

        // Jenkins has no Python, so we run the script in a small Python container
        sh '''
          docker run --rm -i --network travel-shared-network \
            -e BASE_URL=https://frontend \
            python:3.13-alpine python3 - < scripts/e2e_test.py
        '''
      }
    }
  }
}
