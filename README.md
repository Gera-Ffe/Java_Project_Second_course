# Сервис для проведения тестов

## Запуск БД
docker compose up -d

## Запуск приложения
./mvnw spring-boot:run
(или Run для TestsApplication в IDE)

## Swagger UI
http://localhost:8080/swagger-ui.html

## Учётные записи
teacher / teacher — TEACHER
alice / alice — STUDENT
bob / bob — STUDENT

## Сценарий
1. Swagger UI -> Authorize -> teacher / teacher
2. POST /api/tests — создать тест
3. POST /api/tests/{id}/questions — добавить вопросы
4. Authorize -> alice / alice
5. GET /api/tests/{id}/take — получить вопросы без правильных ответов
6. POST /api/tests/{id}/attempts — отправить попытку
7. Authorize -> bob / bob, повторить п.5–6
8. Authorize -> teacher / teacher
9. GET /api/tests/{id}/results — результаты
10. POST /api/tests/{id}/close — закрыть тест
11. Authorize -> alice / alice -> POST /api/tests/{id}/attempts -> 409 Test is closed