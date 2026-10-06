# Jenkins setup

### Configure infra
- **Jenkins:** go settings > credentials > add credential > secret file: upload .env file with name(ID) "TRAVEL-ENV"
- **Sonarqube:** go my account > security > Generate token with name "TRAVEL-PLAN-TOKEN" and type "Global Analysis Token"
- **Sonarqube:** go administration > configuration > webhooks: add jenkins url webhook: "http://jenkins:8080/sonarqube-webhook/"
- **Jenkins:** go settings > credentials > add credential > secret text: select secret text and put sonarqube global token with name(ID)
- **Jenkins:** settings > plugins: install sonarqube scanner plugin
- **Jenkins:** settings > system > go Sonarqube servers section: add sonarqube server with name "sonar-server" and url "http://sonarqube:9000" and select sonarqube     global token


### Create jobs
- **Jenkins:** create a pipline and select github repository and add credentials type "username and password" and set name(ID) "github-token" and select "Github hook trigger" to trigger new commits in main branch
- **Jenkins:** create a multibranch pipline to trigger pull requests: in behavior section select just (Discover pull requests from origin => Both the current pull request revision and the pull request merged with the current target branch revision)

### Create github webhook

to trigger new commits we need to add webhook:
Go repo settings > add webhook > set http://jenkins_url/github-webhook/ and select on push and pull request

