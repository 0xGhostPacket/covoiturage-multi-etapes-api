# CI/CD Pipeline --- covoiturage-api

## 1. Project overview

This document explains the CI/CD environment implemented for the
**covoiturage-api** Spring Boot project. It is intended to help a tutor
understand the architecture, setup, configuration, execution workflow,
and commands used.

**Source repository:**
https://github.com/0xGhostPacket/covoiturage-multi-etapes-api\
**Default branch:** `main`\
**Application:** Spring Boot REST API\
**Java:** 21\
**Build tool:** Maven Wrapper\
**Database:** PostgreSQL 16\
**CI server:** Jenkins (Docker)\
**Code-quality platform:** SonarQube (Docker)\
**Public webhook tunnel:** ngrok

> Scope: the Spring Boot application itself is **not Dockerized**.
> Docker is used for the supporting services (Jenkins, SonarQube, and
> PostgreSQL). Jenkins builds and tests the application using the
> repository's Maven Wrapper.

------------------------------------------------------------------------

## 2. Objectives

The pipeline automates the main quality checks whenever code is pushed
to GitHub:

1.  Retrieve the latest source code from GitHub.
2.  Compile and package the Spring Boot application.
3.  Execute automated tests.
4.  Generate the JaCoCo test-coverage report.
5.  Submit source-code analysis to SonarQube.
6.  Wait for the SonarQube Quality Gate result.
7.  Publish test reports and archive useful build outputs in Jenkins.

The goal is to detect build, test, and code-quality problems early and
provide a repeatable process.

## 3. Architecture

``` text
Developer
   |
   | git push (main)
   v
GitHub repository
   |
   | HTTP POST webhook: /github-webhook/
   v
ngrok public HTTPS tunnel
   |
   v
Jenkins (Docker, localhost:8081)
   |
   | 1. Checkout
   | 2. Maven clean verify
   | 3. JaCoCo report
   | 4. SonarQube analysis
   | 5. Wait for Quality Gate
   |
   +--------------------------+
   |                          |
   v                          v
PostgreSQL                 SonarQube
(host.docker.internal:     (host.docker.internal:
 5432)                      9000)
                              |
                              | POST webhook:
                              | /sonarqube-webhook/
                              v
                            Jenkins

Jenkins stores build history, test results and archived artifacts.
```

### Service addresses and ports

  -------------------------------------------------------------------------
  Service                 Local address             Purpose
  ----------------------- ------------------------- -----------------------
  Jenkins                 `http://localhost:8081`   Pipeline configuration
                                                    and build results

  SonarQube               `http://localhost:9000`   Code-quality dashboard

  PostgreSQL              `localhost:5432`          Application database

  ngrok                   Public HTTPS forwarding   Makes the local Jenkins
                          URL                       endpoint reachable by
                                                    GitHub and SonarQube
  -------------------------------------------------------------------------

The Jenkins container uses `host.docker.internal` to reach services
published on the host machine. Therefore, the database URL used by the
Jenkins pipeline is:

``` text
jdbc:postgresql://host.docker.internal:5432/covoiturage_db
```

The application's local development configuration may use `localhost`
when the application runs directly on the host.

------------------------------------------------------------------------

## 4. Tools and technologies

  -----------------------------------------------------------------------
  Tool                                Role
  ----------------------------------- -----------------------------------
  Git and GitHub                      Source-code version control and
                                      push events

  Docker Desktop                      Runs Jenkins, SonarQube and
                                      PostgreSQL containers

  Jenkins LTS with JDK 21             Automates the CI pipeline

  Java 21                             Application runtime and build JDK

  Maven Wrapper (`mvnw`)              Reproducible Maven build without
                                      requiring a separately installed
                                      Maven

  JUnit / project test framework      Automated tests

  JaCoCo 0.8.13                       Measures test coverage and creates
                                      XML/HTML reports

  SonarQube                           Static analysis and Quality Gate

  ngrok                               Exposes local Jenkins to external
                                      webhook senders
  -----------------------------------------------------------------------

------------------------------------------------------------------------

## 5. Environment setup

### 5.1 Prerequisites

Install and verify:

-   Docker Desktop
-   Git
-   Java 21 for local development
-   IntelliJ IDEA or another Java IDE
-   ngrok account and ngrok CLI
-   Access to the GitHub repository

The project already contains the Maven Wrapper (`mvnw`, `mvnw.cmd`, and
`.mvn/`).

### 5.2 Start the Docker services

The environment uses these containers:

-   `jenkins` --- image `jenkins/jenkins:lts-jdk21`, host port `8081`
    mapped to container port `8080`, persistent volume `jenkins_home`.
-   `sonarqube` --- image `sonarqube:latest`, host port `9000`.
-   `covoiturage_db` --- image `postgres:16-alpine`, host port `5432`.

Check their status:

``` powershell
docker ps
```

List all containers, including stopped ones:

``` powershell
docker ps -a
```

If the containers already exist but are stopped, start them:

``` powershell
docker start jenkins
docker start sonarqube
docker start covoiturage_db
```

Check logs if a service does not start:

``` powershell
docker logs jenkins
docker logs sonarqube
docker logs covoiturage_db
```

Open the service dashboards:

-   Jenkins: http://localhost:8081
-   SonarQube: http://localhost:9000

**Note:** These are the container names, images, ports and volume
arrangement used in this environment. The commands above start existing
containers; they do not recreate them. Preserve the Jenkins volume
because it contains Jenkins configuration, plugins, jobs and
credentials.

### 5.3 Verify network access from Jenkins

Jenkins runs inside Docker, so `localhost` inside the Jenkins container
refers to the Jenkins container itself. The host's published services
are reached using `host.docker.internal`.

Useful checks:

``` powershell
docker exec jenkins java -version
docker exec jenkins git --version
```

The following addresses must be reachable from Jenkins:

``` text
http://host.docker.internal:9000
host.docker.internal:5432
```

------------------------------------------------------------------------

## 6. Configure the project for coverage

JaCoCo is configured in the project's `pom.xml`. The configured plugin
version is **0.8.13**.

The Maven build lifecycle runs tests and generates the JaCoCo report.
The XML report consumed by SonarQube is expected at:

``` text
target/site/jacoco/jacoco.xml
```

The HTML report can be opened locally after a build at:

``` text
target/site/jacoco/index.html
```

Run the build locally from the project root:

**Windows PowerShell:**

``` powershell
.\mvnw.cmd -B clean verify
```

**Linux shell (as used inside the Jenkins agent):**

``` bash
chmod +x mvnw
./mvnw -B clean verify
```

The `clean verify` command removes old build output, compiles the
project, runs the tests and executes the configured Maven
verification/reporting lifecycle.

------------------------------------------------------------------------

## 7. Configure SonarQube

### 7.1 Create a SonarQube token

1.  Open SonarQube at `http://localhost:9000`.
2.  Sign in with the configured administrator/user account.
3.  Generate a user token from the account security settings.
4.  Copy the token securely. Do not commit it to GitHub or write it
    directly in the `Jenkinsfile`.

### 7.2 Configure Jenkins credentials

In Jenkins:

1.  Open **Manage Jenkins → Credentials**.
2.  Add a **Secret text** credential.
3.  Store the SonarQube token as the secret.
4.  Use the credential ID configured in Jenkins: `sonarqube-token`.

Do not include the actual token in this README, source code,
screenshots, or Git history.

### 7.3 Configure the SonarQube server in Jenkins

In **Manage Jenkins → System**:

-   Server name: `SonarQube`
-   Server URL: `http://host.docker.internal:9000`
-   Authentication token: select the `sonarqube-token` credential

Save the configuration and use the Jenkins connection test if available.

### 7.4 SonarQube project

The pipeline uses:

``` text
Project key: covoiturage-api
Project name: covoiturage-api
```

The Maven scanner is run with the JaCoCo XML report path:

``` text
target/site/jacoco/jacoco.xml
```

------------------------------------------------------------------------

## 8. Configure ngrok

GitHub and SonarQube need to send webhook requests to Jenkins. Since
Jenkins is running locally, ngrok provides a public HTTPS forwarding
address.

Start the tunnel in a separate terminal:

``` powershell
ngrok http 8081
```

Keep this terminal open while testing webhooks. The forwarding address
shown by ngrok is used as the base URL.

**Important:** The free ngrok URL may change when the tunnel is
restarted. If it changes, update both GitHub and SonarQube webhook URLs.

### 8.1 GitHub webhook

In the GitHub repository:

1.  Open **Settings → Webhooks → Add webhook** (or edit the existing
    webhook).
2.  Set **Payload URL** to:

``` text
https://YOUR-NGROK-DOMAIN/github-webhook/
```

3.  Set content type to `application/json`.
4.  Select **Just the push event**.
5.  Keep the webhook active.
6.  Save the webhook.
7.  Open **Recent Deliveries** and confirm that the delivery succeeds.

The `/github-webhook/` path is Jenkins' GitHub webhook endpoint. Do not
use only the ngrok root URL.

### 8.2 SonarQube webhook

In SonarQube:

1.  Open the project/server webhook settings.
2.  Add a webhook with this URL:

``` text
https://YOUR-NGROK-DOMAIN/sonarqube-webhook/
```

3.  Save it and use the webhook test function if available.

This callback allows Jenkins' `waitForQualityGate` step to receive the
analysis result. The GitHub and SonarQube endpoints are different and
must not be mixed up.

------------------------------------------------------------------------

## 9. Configure the Jenkins Pipeline job

Create a Pipeline job in Jenkins:

1.  Select **New Item**.
2.  Enter the job name `covoiturage-api-pipeline`.
3.  Select **Pipeline** and create the job.
4.  Open **Configure**.

### 9.1 Build trigger

Under **Build Triggers**, enable:

``` text
GitHub hook trigger for GITScm polling
```

This lets the GitHub push webhook trigger SCM polling and start a build
when the configured repository changes.

### 9.2 Pipeline definition

Under the **Pipeline** section, configure:

  ---------------------------------------------------------------------------------------------------------
  Field                               Value
  ----------------------------------- ---------------------------------------------------------------------
  Definition                          Pipeline script from SCM

  SCM                                 Git

  Repository URL                      `https://github.com/0xGhostPacket/covoiturage-multi-etapes-api.git`

  Branch Specifier                    `*/main`

  Script Path                         `Jenkinsfile`
  ---------------------------------------------------------------------------------------------------------

Save the job.

The `Jenkinsfile` must be in the repository root, alongside `pom.xml`
and `mvnw`.

------------------------------------------------------------------------

## 10. Jenkinsfile --- pipeline definition

The following is the pipeline structure used for this project. The file
in the GitHub repository is the source of truth; if it has been updated,
use the committed version.

``` groovy
pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        timeout(time: 30, unit: 'MINUTES')
    }

    environment {
        SPRING_DATASOURCE_URL = 'jdbc:postgresql://host.docker.internal:5432/covoiturage_db'
    }

    stages {
        stage('Checkout') {
            steps {
                echo 'Checking out source code from GitHub...'
                checkout scm
            }
        }

        stage('Build & Test') {
            steps {
                echo 'Building application and running tests...'
                sh 'chmod +x mvnw'
                sh './mvnw -B clean verify'
            }
        }

        stage('SonarQube Analysis') {
            steps {
                echo 'Starting SonarQube analysis...'
                withSonarQubeEnv('SonarQube') {
                    sh '''
                        ./mvnw -B \
                        org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \
                        -Dsonar.projectKey=covoiturage-api \
                        -Dsonar.projectName=covoiturage-api \
                        -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
                    '''
                }
            }
        }

        stage('Quality Gate') {
            steps {
                echo 'Waiting for SonarQube Quality Gate...'
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }
    }

    post {
        always {
            echo 'Publishing test results and build artifacts...'
            junit(
                testResults: 'target/surefire-reports/*.xml',
                allowEmptyResults: true
            )
            archiveArtifacts(
                artifacts: 'target/site/jacoco/**, target/surefire-reports/**, target/*.jar',
                allowEmptyArchive: true
            )
        }
        success {
            echo 'CI pipeline completed successfully!'
        }
        failure {
            echo 'CI pipeline failed. Check the stage logs.'
        }
    }
}
```

### Pipeline stages explained

  -----------------------------------------------------------------------
  Stage                               What it does
  ----------------------------------- -----------------------------------
  Checkout                            Checks out the source code from the
                                      configured GitHub SCM repository.

  Build & Test                        Runs Maven `clean verify`, which
                                      compiles the application, executes
                                      tests and generates configured
                                      reports.

  SonarQube Analysis                  Sends the code and JaCoCo coverage
                                      report to SonarQube for analysis.

  Quality Gate                        Waits for the SonarQube result.
                                      `abortPipeline: true` makes the
                                      pipeline fail if the Quality Gate
                                      is not passed.

  Post actions                        Publishes JUnit XML test results
                                      and archives available JaCoCo
                                      reports, test reports and JAR
                                      files.
  -----------------------------------------------------------------------

The pipeline sets `SPRING_DATASOURCE_URL` to the PostgreSQL address
reachable from the Jenkins container. This is a Spring Boot
environment-variable override for the datasource URL.

------------------------------------------------------------------------

## 11. Commands used during development and operation

Run commands from the project root unless otherwise stated.

### Git commands

Check changed files:

``` powershell
git status
```

Add the Jenkinsfile:

``` powershell
git add Jenkinsfile
```

Commit it:

``` powershell
git commit -m "Add Jenkins CI/CD pipeline"
```

Push to the main branch:

``` powershell
git push origin main
```

A normal code update can use:

``` powershell
git add .
git commit -m "Describe your change"
git push origin main
```

### Maven commands

Windows PowerShell:

``` powershell
.\mvnw.cmd -B clean verify
```

Jenkins/Linux shell:

``` bash
chmod +x mvnw
./mvnw -B clean verify
```

### Docker commands

``` powershell
docker ps
docker ps -a
docker start jenkins
docker start sonarqube
docker start covoiturage_db
docker logs jenkins
docker logs sonarqube
docker logs covoiturage_db
```

### ngrok command

``` powershell
ngrok http 8081
```

Keep the tunnel running during webhook testing.

### SonarQube analysis command

The analysis is executed by the Jenkinsfile. The Maven command is:

``` bash
./mvnw -B \
  org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \
  -Dsonar.projectKey=covoiturage-api \
  -Dsonar.projectName=covoiturage-api \
  -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
```

In Jenkins, this command runs inside `withSonarQubeEnv('SonarQube')`,
which supplies the configured SonarQube connection and authentication.

------------------------------------------------------------------------

## 12. End-to-end workflow --- from code change to result

This is the normal workflow after the environment and Jenkins job have
been configured.

1.  Start Docker Desktop.

2.  Start the existing containers if they are stopped:

    ``` powershell
    docker start jenkins
    docker start sonarqube
    docker start covoiturage_db
    ```

3.  Start ngrok:

    ``` powershell
    ngrok http 8081
    ```

4.  Confirm the GitHub and SonarQube webhook URLs still use the current
    ngrok domain.

5.  Make a code change in the project.

6.  Run tests locally if desired:

    ``` powershell
    .\mvnw.cmd -B clean verify
    ```

7.  Commit and push the change:

    ``` powershell
    git add .
    git commit -m "Describe your change"
    git push origin main
    ```

8.  GitHub sends a `push` event to the Jenkins `/github-webhook/`
    endpoint through ngrok.

9.  Jenkins starts the `covoiturage-api-pipeline` job.

10. Jenkins checks out the latest `main` branch.

11. Maven builds the application and runs automated tests.

12. JaCoCo produces the coverage report.

13. Jenkins submits the analysis to SonarQube.

14. SonarQube processes the report and evaluates the Quality Gate.

15. SonarQube notifies Jenkins through `/sonarqube-webhook/`.

16. Jenkins completes the Quality Gate stage and records the final build
    status.

17. Jenkins publishes test results and archives configured artifacts.

### How to inspect a build

1.  Open `http://localhost:8081`.
2.  Select `covoiturage-api-pipeline`.
3.  Open the latest build number.
4.  Select **Console Output** to inspect the commands and stage logs.
5.  Check the job page for the SonarQube Quality Gate result and
    archived artifacts.

------------------------------------------------------------------------

## 13. Validation and observed result

During the initial integrated pipeline run, the Maven build and
SonarQube scanner completed successfully. Jenkins then received the
SonarQube server-side Quality Gate result.

The Jenkins job dashboard displayed:

  Validation                         Observed result
  ---------------------------------- ------------------------
  GitHub webhook delivery            Successful delivery
  Maven build                        `BUILD SUCCESS`
  SonarScanner engine                Completed successfully
  SonarQube server-side processing   Success
  SonarQube Quality Gate             **Passed**

The SonarQube project dashboard previously showed a Quality Gate pass, A
ratings for Security, Reliability and Maintainability, and 92.2%
coverage on the displayed 425 lines to cover. These are results from the
analysis at that time, not a guarantee for future commits. The dashboard
may change when the code changes or a new analysis is run.

------------------------------------------------------------------------

## 14. Troubleshooting

### GitHub webhook delivery fails

-   Confirm ngrok is running and forwarding to local port `8081`.
-   Confirm the Payload URL ends with `/github-webhook/`.
-   Check GitHub **Settings → Webhooks → Recent Deliveries**.
-   Open the failed delivery and inspect its response status and
    response body.
-   If the ngrok domain changed, update the GitHub webhook URL.

### Jenkins does not start a build after a push

-   Confirm **GitHub hook trigger for GITScm polling** is enabled in the
    job's Build Triggers.
-   Confirm the job uses the correct GitHub repository and `*/main`
    branch.
-   Confirm the `Jenkinsfile` exists at the repository root.
-   Confirm the webhook delivery in GitHub is successful.
-   Check Jenkins job build history and system logs.

### SonarQube analysis cannot connect

-   Confirm the SonarQube container is running.
-   From Jenkins, use `http://host.docker.internal:9000`, not
    `http://localhost:9000`.
-   Confirm the Jenkins SonarQube server configuration is named
    `SonarQube`.
-   Confirm the `sonarqube-token` credential is valid and selected.

### Quality Gate remains pending or times out

-   Confirm the SonarQube webhook is configured with the current ngrok
    domain and `/sonarqube-webhook/` path.
-   Confirm ngrok is still running.
-   Check SonarQube's background tasks and webhook delivery details.
-   Inspect Jenkins Console Output for the exact error.

### Maven cannot execute `mvnw`

-   Confirm `mvnw` is at the repository root.
-   The Jenkinsfile applies `chmod +x mvnw` before executing it.
-   Confirm the wrapper files and `.mvn/` directory are committed to
    Git.

### Jenkins cannot connect to PostgreSQL

-   Confirm the `covoiturage_db` container is running and port `5432` is
    published.
-   Use `host.docker.internal` in the Jenkins datasource URL.
-   Verify the configured database name and credentials match the local
    PostgreSQL container.
-   Do not place database passwords in the public repository.

------------------------------------------------------------------------

## 15. Security and operational notes

-   Never commit SonarQube tokens, database passwords, or other secrets
    to GitHub.
-   Store CI credentials in Jenkins Credentials.
-   The ngrok public URL exposes the Jenkins webhook endpoint to the
    internet while the tunnel is active. Keep Jenkins secured and use
    the tunnel only as needed.
-   A free ngrok URL may change after restarting the tunnel; update both
    webhook configurations if it changes.
-   PostgreSQL is a development database in this academic setup. The
    pipeline is configured to reach it from Jenkins. Avoid using
    production data for tests.
-   The application itself is not built into a Docker image by this
    pipeline. The pipeline covers source checkout, build, tests,
    coverage, static analysis and Quality Gate validation; it does not
    deploy the application.

------------------------------------------------------------------------

## 16. Conclusion

The project now has an automated CI pipeline connected to GitHub. A push
to the `main` branch can notify Jenkins through a GitHub webhook.
Jenkins builds and tests the Spring Boot application, generates JaCoCo
coverage data, sends the analysis to SonarQube, and waits for the
Quality Gate result.

This provides a repeatable quality-control workflow and gives the
development team and tutor visible evidence through Jenkins build
history, test reports, archived artifacts and the SonarQube dashboard.

**Main project links**

-   GitHub repository:
    https://github.com/0xGhostPacket/covoiturage-multi-etapes-api
-   Jenkins: http://localhost:8081
-   Jenkins job: http://localhost:8081/job/covoiturage-api-pipeline/
-   SonarQube: http://localhost:9000
