# CI/CD Notes – Hikaya Hotel Booking Backend

## Trigger rule
The CI/CD pipeline is implemented using GitHub Actions and is triggered automatically on every push to the `main` branch. This means that when an approved backend change is pushed to `main`, the workflow starts and deploys the updated application to the existing AWS ECS Fargate service.

## Pipeline stages
The workflow first checks out the repository and sets up Java 21. It then runs Maven tests using `mvn test`. After the tests pass, the workflow packages the Spring Boot application into a JAR file. Then it authenticates to AWS using temporary AWS Academy credentials stored as GitHub repository secrets.

After authentication, the workflow logs in to Amazon ECR, builds a Docker image, tags it, and pushes it to the ECR repository `hikaya-backend`. The workflow then downloads the current ECS task definition, renders a new task definition with the updated container image, and deploys it to the ECS service `hikaya-backend-task-service-86a4exdo` in the cluster `outgoing-rabbit-09oci2`.

## Image versioning
Each Docker image is tagged with the Git commit SHA using `${{ github.sha }}`. This gives every build a unique version that can be traced back to the exact source-code commit. The image is also tagged as `latest` for convenience. In ECR, the successful image appears with both the commit SHA tag and the `latest` tag.

## Secrets and credentials
The workflow does not store database credentials or JWT secrets directly in the YAML file. Runtime application secrets such as `DB_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET_KEY` remain stored in AWS Secrets Manager and are injected into the ECS task at runtime. GitHub Secrets only store temporary AWS Academy credentials needed by GitHub Actions to push images and update ECS.

## Smoke test
After deployment, the workflow performs a smoke test by calling the public ALB health endpoint:
`http://hikaya-alb-1137206756.us-east-1.elb.amazonaws.com/actuator/health`

The deployment is considered successful only if the endpoint returns HTTP 200 and the response contains `"status":"UP"`.

## Rollback plan
If a deployment fails or introduces a bug, rollback can be done by redeploying a previous ECS task definition revision. For example, the service can be updated from the current revision back to an earlier stable revision such as `hikaya-backend-task:2`. Another rollback option is to retag a previous stable image in ECR and deploy a new task definition using that image. ECS keeps task definition revisions, which makes it possible to return to a previously working application version.