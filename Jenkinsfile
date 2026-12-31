pipeline {
  agent any

  tools {
    maven 'Maven3'   // Configure Maven 3 in Jenkins -> Global Tool Configuration
    jdk 'JDK21'      // Configure JDK 21 in Jenkins -> Global Tool Configuration
  }

  environment {
    AWS_REGION       = 'ap-south-1'
    ECR_REGISTRY     = '123456789012.dkr.ecr.ap-south-1.amazonaws.com'
    ECR_REPOSITORY   = 'cafe-loyalty-java'
    EKS_CLUSTER_NAME = 'cafe-loyalty-eks'
    K8S_NAMESPACE    = 'default'
    IMAGE_TAG        = "${env.BUILD_NUMBER}-${env.GIT_COMMIT.take(7)}"
    FULL_IMAGE       = "${ECR_REGISTRY}/${ECR_REPOSITORY}:${IMAGE_TAG}"
  }

  stages {
    stage('Checkout') {
      steps {
        checkout scm
      }
    }

    stage('Maven Clean & Validate') {
      steps {
        sh 'mvn clean validate'
      }
    }

    stage('Maven Test') {
      steps {
        sh 'mvn test'
      }
      post {
        always {
          junit '**/target/surefire-reports/*.xml'
        }
      }
    }

    stage('SonarQube Analysis') {
      steps {
        withSonarQubeEnv('SonarQube') {
          sh 'mvn sonar:sonar -Dsonar.projectKey=cafe-loyalty-java'
        }
      }
    }

    stage('Maven Package (JAR)') {
      steps {
        sh 'mvn package -DskipTests'
      }
    }

    stage('Trivy FS Scan') {
      steps {
        sh 'trivy fs --exit-code 0 --severity HIGH,CRITICAL .'
      }
    }

    stage('Docker Build') {
      steps {
        sh "docker build -t ${FULL_IMAGE} ."
      }
    }

    stage('Trivy Image Scan') {
      steps {
        sh "trivy image --exit-code 0 --severity HIGH,CRITICAL ${FULL_IMAGE}"
      }
    }

    stage('Push to AWS ECR') {
      steps {
        withCredentials([[$class: 'AmazonWebServicesCredentialsBinding', credentialsId: 'aws-creds']]) {
          sh """
            aws ecr get-login-password --region ${AWS_REGION} | docker login --username AWS --password-stdin ${ECR_REGISTRY}
            docker push ${FULL_IMAGE}
          """
        }
      }
    }

    stage('Deploy to AWS EKS') {
      steps {
        withCredentials([[$class: 'AmazonWebServicesCredentialsBinding', credentialsId: 'aws-creds']]) {
          sh """
            aws eks update-kubeconfig --region ${AWS_REGION} --name ${EKS_CLUSTER_NAME}
            kubectl apply -n ${K8S_NAMESPACE} -f k8s/deployment.yaml
            kubectl apply -n ${K8S_NAMESPACE} -f k8s/service.yaml
            kubectl set image -n ${K8S_NAMESPACE} deployment/cafe-loyalty-java cafe-loyalty-java=${FULL_IMAGE}
            kubectl rollout status -n ${K8S_NAMESPACE} deployment/cafe-loyalty-java --timeout=120s
          """
        }
      }
    }
  }

  post {
    always {
      sh "docker rmi ${FULL_IMAGE} || true"
    }
  }
}
