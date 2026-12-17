# Jenkins Setup

## Configure Infrastructure

### Jenkins — Configure Credentials

1. Go to **Jenkins → Manage Jenkins → Credentials**.
2. Add a new credential for .env file:

   * **Kind:** Secret file
   * **File:** Upload the `.env` file.
   * **ID:** `TRAVEL-ENV`

2. Add a new credential for certs:

   * **Kind:** Secret file
   * **File:** Upload the `server.crt` file.
   * **ID:** `SERVER-CERT`

   * **Kind:** Secret file
   * **File:** Upload the `server.key` file.
   * **ID:** `SERVER-KEY`

### Jenkins — Install NodeJs plugin
1. Go to **Jenkins → Manage Jenkins → Plugins**.
2. Search for and install the **NodeJS** plugin.

### Jenkins — Add NodeJS tool
1. Go to **Jenkins → Manage Jenkins → Global Tool Configuration**.
2. **Scroll to the NodeJS section and click `Add NodeJS`**.
3. **Provide a name `NodeJS` and select the desired version**.
4. **Check `Install automatically`**.

### SonarQube — Generate an Authentication Token

1. Go to **SonarQube → My Account → Security**.
2. Generate a new token:

   * **Name:** `TRAVEL-PLAN-TOKEN`
   * **Type:** Global Analysis Token
3. Copy the generated token.

### Jenkins — Add the SonarQube Token

1. Go to **Jenkins → Manage Jenkins → Credentials**.
2. Add a new credential:

   * **Kind:** Secret text
   * **Secret:** Paste the SonarQube global analysis token.
   * **ID:** Use a descriptive ID, for example `sonarqube-token`.
   
### SonarQube — Configure the Jenkins Webhook

1. Go to **SonarQube → Administration → Configuration → Webhooks**.
2. Add a new webhook:

   * **Name:** `Jenkins`
   * **URL:** `http://jenkins:8080/sonarqube-webhook/`

### Jenkins — Install the SonarQube Scanner Plugin

1. Go to **Jenkins → Manage Jenkins → Plugins**.
2. Search for and install the **SonarQube Scanner for Jenkins** plugin.

### Jenkins — Add sonarscanner tool
1. Go to **Jenkins → Manage Jenkins → Tools**.
2. **Scroll to the SonarQube Scanner section and click `Add SonarQube Scanner`**.
3. **Provide a name `sonarscan` and select the desired version**.
4. **Check `Install automatically`**.

### Jenkins — Configure the SonarQube Server

1. Go to **Jenkins → Manage Jenkins → System**.
2. Find the **SonarQube servers** section.
3. Add a SonarQube server:

   * **Name:** `sonar-server`
   * **Server URL:** `http://sonarqube:9000`
   * **Authentication token:** Select the SonarQube token credential created earlier.

---

# Create Jenkins Jobs

## Create a Pipeline for the Main Branch

1. Go to **Jenkins → New Item** and create a **Pipeline** job.
2. Configure the pipeline to use the GitHub repository.
3. Add GitHub credentials:

   * **Kind:** Username with password
   * **ID:** `github-token`
   * Use your GitHub username and Personal Access Token.
4. Configure the build trigger:

   * Enable **GitHub hook trigger for GITScm polling**.
5. Configure the pipeline to build the `main` branch.

## Create a Multibranch Pipeline for Pull Requests

1. Create a new **Multibranch Pipeline** job.
2. Configure the GitHub repository as the branch source.
3. Under **Behaviors**, configure pull-request discovery.
4. Select:

   **Discover pull requests from origin**

   and choose:

   **The pull request's merged result**

   This allows Jenkins to build the result of merging the pull request into the current target branch.

---

# Configure the GitHub Webhook

To trigger Jenkins when new commits are pushed or pull requests are created or updated:

1. Go to the GitHub repository.
2. Open **Settings → Webhooks**.
3. Click **Add webhook**.
4. Configure the webhook:

   * **Payload URL:** `http://<jenkins-url>/github-webhook/`
   * **Content type:** `application/json`
   * Select **Just the push event** and **Pull requests**.
5. Save the webhook.

GitHub will then notify Jenkins whenever a commit is pushed or a pull request is created or updated.


