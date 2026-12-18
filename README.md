# ci-cd

Spring Boot app built by Jenkins, pushed to Docker Hub and deployed to Kubernetes with ArgoCD.

On every push to main, Jenkins builds and tests the jar, pushes the image, and commits the new tag to `k8s/kustomization.yaml`. ArgoCD picks up that commit and rolls it out.

```
app/       Spring Boot app + Dockerfile
k8s/       Deployment, Service, kustomization
argocd/    ArgoCD Application
Jenkinsfile
```

## Run locally

```bash
cd app
mvn test
mvn package && java -jar target/sample-app.jar
curl localhost:8080/api/hello?name=Esha
```

## Jenkins

The agent needs Docker. Plugins: Pipeline, Git, Docker Pipeline, Credentials Binding, JUnit, Timestamper, Workspace Cleanup.

Credentials (username + password):

- `dockerhub-creds`: Docker Hub user and access token
- `github-creds`: GitHub user and a token that can push to this repo

Point a Multibranch Pipeline at the repo's HTTPS URL.

## ArgoCD

```bash
kubectl apply -n argocd -f argocd/application.yaml
```

The image in `k8s/kustomization.yaml` is `CHANGE_ME` until Jenkins runs on main once.
For a private repo, run `argocd repo add` with a token first.

```bash
kubectl -n sample-app port-forward svc/sample-app 8080:80
curl localhost:8080/api/hello
```
