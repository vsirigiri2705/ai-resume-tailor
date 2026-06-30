.PHONY: db backend frontend dev clean

db:
	docker-compose up -d postgres

backend:
	cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local

frontend:
	cd frontend && npm start

dev: db
	$(MAKE) -j2 backend frontend

clean:
	docker-compose down -v
	cd frontend && rm -rf node_modules build
	cd backend && ./mvnw clean

docker-up:
	docker-compose up --build

test-backend:
	cd backend && ./mvnw test

test-frontend:
	cd frontend && npm test -- --watchAll=false
