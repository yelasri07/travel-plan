pipeline {
  agent any

  environment {
    PROJECT_PATH = '/projects/projects-prod-configs/projects-backend'
    COMPOSE_FILE = 'docker-compose.staging.yml'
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

          echo "$services"

          env.CHANGED_SERVICES = services

          echo "Services to deploy: ${env.CHANGED_SERVICES ?: '(none)'}"
        }
      }
    }

    // stage('Deploy') {
    //   when { expression { return env.CHANGED_SERVICES?.trim() } }
    //   steps {
    //     withCredentials([usernamePassword(
    //       credentialsId: 'github_classic_token',
    //       usernameVariable: 'GIT_USER',
    //       passwordVariable: 'GIT_TOKEN'
    //     )]) {
    //       sh '''
    //         set -eu
    //         git config --global --add safe.directory "${PROJECT_PATH}"
    //         cd "${PROJECT_PATH}"
    //         git remote set-url origin "https://github.com/<org>/projects-backend.git"
    //         git -c credential.helper= \
    //             -c "credential.helper=!f() { echo username=\({GIT_USER}; echo password=\){GIT_TOKEN}; }; f" \
    //             pull origin staging
    //         docker compose -f "\({COMPOSE_FILE}" up -d --build \){CHANGED_SERVICES}
    //       '''
    //     }
    //     echo "Deployed: ${env.CHANGED_SERVICES}"
    //   }
    // }

    // stage('Skip Deployment') {
      // when { expression { return !env.CHANGED_SERVICES?.trim() } }
      // steps { echo "No service changes detected — nothing to deploy." }

      // steps {
      //   script {
      //     echo "${CHANGED_SERVICES}"
      //     echo "${env.CHANGED_SERVICES}"

      //     def services = "${env.CHANGED_SERVICES}".split(' ')
      //     echo "$services"
      //   }
      // }
    // }
  }
}
