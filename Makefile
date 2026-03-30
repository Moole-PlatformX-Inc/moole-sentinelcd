SHELL := /bin/bash

.PHONY: help redis-up redis-down backend-auth backend-gateway backend-git backend-discovery frontend install dev

help:
	@echo "Targets:"
	@echo "  make redis-up        Start redis (docker compose)"
	@echo "  make redis-down      Stop redis"
	@echo "  make backend-auth    Run auth-service (8081)"
	@echo "  make backend-gateway Run api-gateway (8080)"
	@echo "  make backend-git     Run git-integration-service (8082)"
	@echo "  make backend-discovery Run discovery-service (8761)"
	@echo "  make frontend        Run frontend (Next dev server)"
	@echo "  make dev             Start everything via scripts (background + pid files)"

redis-up:
	docker compose up -d

redis-down:
	docker compose down

backend-auth:
	cd backend && mvn spring-boot:run -pl auth-service

backend-gateway:
	cd backend && mvn spring-boot:run -pl api-gateway

backend-git:
	cd backend && mvn spring-boot:run -pl git-integration-service

backend-discovery:
	cd backend && mvn spring-boot:run -pl discovery-service

frontend:
	cd frontend && npm run dev

install:
	cd frontend && npm install

dev:
	./scripts/dev-start.sh

