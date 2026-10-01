pipeline {
  agent any

  environment {
    PROJECT_PATH = "/projects/projects-prod-configs/projects-backend"
    COMPOSE_FILE = "docker-compose.staging.yml"
  }

  stages {

    // stage('Checkout') {
    //   steps {
    //     checkout scm
    //     echo "Checkout completed for branch: ${env.BRANCH_NAME ?: 'staging'}"
    //   }
    // }

    stage('Detect Changes') {
      steps {
        script {
          def changedFiles = sh(
            script: "git diff --name-only HEAD~1 HEAD",
            returnStdout: true
          ).trim()

          echo "Changed files:\n${changedFiles}"

        //   def services = [] as Set
        //   changedFiles.split('\n').each { file ->
        //     def svc  = file =~ /^apps\/services\/([a-z0-9-]+)\//
        //     def gw   = file =~ /^apps\/gateways\/([a-z0-9-]+)\//
        //     def core = file =~ /^apps\/core\/([a-z0-9-]+)\//
        //     if (svc)  { services << svc[0][1]  }
        //     if (gw)   { services << gw[0][1]   }
        //     if (core) { services << core[0][1] }
        //   }
        //   services = services.findAll { !it.endsWith('-e2e') }
        //   env.CHANGED_SERVICES = services.join(' ')

        //   echo "Services to deploy: ${env.CHANGED_SERVICES ?: '(none)'}"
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
    //   when { expression { return !env.CHANGED_SERVICES?.trim() } }
    //   steps { echo "No service changes detected — nothing to deploy." }
    // }
  }
}