pipeline {
  agent any

  environment {
    COMPOSE_FILE = 'docker-compose.yml'
  }

  stages {
    stage('Detect Changes') {
      steps {
        script {
          def changedFiles = sh(
            script: 'git diff --name-only HEAD~1 HEAD',
            returnStdout: true
          ).trim()

          def services = [] as Set
          changedFiles.split('\n').each { file ->
            def backend_svc  = file =~ /^backend\/([a-z0-9-]+)\//
            if (backend_svc)  { services << backend_svc[0][1]  }
          }

          env.CHANGED_SERVICES = services.join(' ')

        // echo "${env.GIT_PREVIOUS_SUCCESSFUL_COMMIT}"
        }
      }
    }

    stage('Build and test backend services') {
      when { expression { return env.CHANGED_SERVICES?.trim() } }

      steps {
        sh "./scripts/build_and_test_backend_services.sh ${CHANGED_SERVICES}"
      }
    }

    stage('Deploy') {
      // when { expression { return env.CHANGED_SERVICES?.trim() } }

      steps {
        withCredentials([
          file(credentialsId: 'TRAVEL-ENV', variable: 'env_file'),
        ]) {
          
          sh '''
            rm .env
            cp $env_file .env
          '''

          // script {
          //   sh '''
          //     ./scripts/deploy.sh ${env.CHANGED_SERVICES}
          //   '''
          // }
        }
        echo "Deployed: ${env.CHANGED_SERVICES}"
      }
    }

    stage('Skip Deployment') {
      when { expression { return !env.CHANGED_SERVICES?.trim() } }
      steps { echo 'No service changes detected — nothing to deploy.' }
    }
  }
}
