pipeline {
  agent any
  triggers {
    pollSCM('H/2 * * * *')
  }
  environment {
    WEB = "chiranantp/t14-frontend:1.1.${BUILD_NUMBER}"
    API = "chiranantp/t14-backend:1.1.${BUILD_NUMBER}"
    HUB = credentials('dockerhub')
  }
  stages {
    stage('Test') {
      steps {
        // IntegrationTest ต้องมี MongoDB จึงข้าม รันเฉพาะ unit test
        sh '''docker run --rm --volumes-from jenkins -w "$WORKSPACE/backend" maven:3.9-eclipse-temurin-17 mvn -B test "-Dtest=!*IntegrationTest"'''
      }
    }
    stage('Build') {
      steps {
        sh 'docker build --platform linux/amd64 -t $WEB frontend'
        sh 'docker build --platform linux/amd64 -t $API backend'
      }
    }
    stage('Push') {
      steps {
        sh 'echo $HUB_PSW | docker login -u $HUB_USR --password-stdin'
        sh 'docker push $WEB'
        sh 'docker push $API'
      }
    }
  }
}
