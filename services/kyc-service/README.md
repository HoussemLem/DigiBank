# Microservice KYC & Verification (`kyc-service`)

Microservice de vérification d'identité client (**Know Your Customer**) de la plateforme **DigiBank**.  
Il gère le cycle de vie des dossiers KYC, le dépôt des pièces justificatives dans **MongoDB**, la validation ou le rejet par un agent, la documentation **Swagger/OpenAPI** et la vérification synchrone de l'existence client auprès de **`USER-SERVICE`** via **OpenFeign + Resilience4j**.

---

## 1. Stack technique

- **Langage / Framework :** Java 17, Spring Boot `4.0.9`, Spring Cloud `2025.1.4`, Maven
- **Web & Validation :** Spring Web MVC, Jakarta Validation (`@NotBlank`, `@NotNull`, `@Size`)
- **Base de données :** Spring Data MongoDB (`mongodb://digibank:digibank@localhost:27017/kyc_db?authSource=admin`)
- **Découverte & Configuration :** Eureka Client (`KYC-SERVICE`, port `8082`), Spring Cloud Config (`http://localhost:8888`), API Gateway (`http://localhost:8080`, route `/api/kyc/**`)
- **Résilience inter-services :** OpenFeign + Circuit Breaker / TimeLimiter **Resilience4j**
- **Sécurité :** OAuth2 Resource Server JWT (Keycloak, realm `digibank` sur `http://localhost:8180`)
- **Documentation API :** `springdoc-openapi-starter-webmvc-ui` `3.0.3`
- **Tests :** JUnit 5, Mockito, `@WebMvcTest` + `MockMvc`

---

## 2. Architecture en couches

Chemin de base : `services/kyc-service/src/main/java/com/digibank/kyc/`

| Package | Rôle | Fichiers principaux |
| :--- | :--- | :--- |
| `model` | Documents MongoDB et énumérations | `KycRequest`, `KycDocument`, `KycStatus`, `DocumentType` |
| `repository` | Accès aux données MongoDB | `KycRequestRepository` (`findByStatus`, `findByUserId`) |
| `dto` | Records d'entrée/sortie et mapping | `KycCreateRequest`, `KycDocumentRequest`, `KycRejectRequest`, `KycResponse`, `KycDocumentResponse`, `KycStatusResponse`, `KycMapper` |
| `service` | Logique métier et machine à états | `KycService` |
| `controller` | API REST documentée Swagger | `KycController` (`/api/kyc`) |
| `client` | Appel Feign vers `USER-SERVICE` + fallback | `UserClient`, `UserClientFallbackFactory`, `UserSummaryResponse` |
| `exception` | Exceptions métier et handler global | `GlobalExceptionHandler`, `ErrorResponse`, `KycNotFoundException`, `DuplicateKycException`, `InvalidKycStateException`, `UserNotFoundException`, `UserServiceUnavailableException` |
| `config` | Sécurité JWT et données initiales | `SecurityConfig`, `KycDataConfig` |

> **Convention appliquée :** les contrôleurs ne manipulent et ne retournent jamais directement les entités MongoDB (`KycRequest`, `KycDocument`), uniquement des DTO (`record`).

---

## 3. Modèle MongoDB (`kyc_db.kyc_requests`)

- **Collection :** `kyc_requests`
- **Champs de `KycRequest` :**
  - `id` (`String`, généré par MongoDB)
  - `userId` (`String`, `@Indexed(unique = true)` — un seul dossier KYC par client)
  - `status` (`KycStatus` : `PENDING`, `UNDER_REVIEW`, `VERIFIED`, `REJECTED` — `PENDING` par défaut)
  - `documents` (`List<KycDocument>` imbriqués directement dans le document)
  - `submittedAt`, `reviewedAt` (`LocalDateTime`)
  - `reviewerId`, `rejectionReason` (`String`)
- **Documents imbriqués (`KycDocument`) :** `type` (`CIN`, `PASSPORT`, `PROOF_OF_ADDRESS`, `SELFIE`), `fileName`, `storagePath`, `uploadedAt`.

---

## 4. Règles métier & machine à états

```text
  [Création] ──► PENDING ──(submit, >= 1 document)──► UNDER_REVIEW ──► VERIFIED
                    │                                       │
             (ajout documents)                              └──(motif >= 5 car.)──► REJECTED
```

1. **Vérification utilisateur (`USER-SERVICE`) :** avant toute création, `KycService.create()` appelle `GET /api/users/{id}` via `UserClient`.
   - Si l'utilisateur n'existe pas (`404`) → `UserNotFoundException` (**`404`**).
   - Si `USER-SERVICE` est arrêté, lent (> 3s) ou si le circuit breaker est ouvert → `UserClientFallbackFactory` retourne un fallback et `KycService` lève `UserServiceUnavailableException` (**`503`**).
2. **Unicité par client :** un utilisateur ne peut avoir qu'une seule demande KYC, sinon `DuplicateKycException` (**`409`**).
3. **Ajout de documents :** autorisé uniquement lorsque `status == PENDING`, sinon `InvalidKycStateException` (**`409`**).
4. **Soumission (`submitForReview`) :** passage `PENDING → UNDER_REVIEW` uniquement s'il y a **au moins 1 document**, sinon **`409`**.
5. **Décision (`approve` / `reject`) :** autorisée uniquement depuis `UNDER_REVIEW`, sinon **`409`**. Des commentaires `TODO` préparent la publication d'événements Kafka (`KycVerified`, `KycRejected`).

---

## 5. Endpoints REST (`/api/kyc`)

Accessibles directement sur `http://localhost:8082/api/kyc` ou via l'API Gateway sur `http://localhost:8080/api/kyc` (avec `Authorization: Bearer <JWT>`).

| Méthode | Chemin | Description | Codes HTTP |
| :--- | :--- | :--- | :--- |
| `POST` | `/requests` | Créer une demande KYC | `201`, `400`, `404`, `409`, `503` |
| `GET` | `/requests?status=` | Lister les demandes (filtre optionnel) | `200` |
| `GET` | `/requests/{id}` | Consulter une demande par ID | `200`, `404` |
| `GET` | `/users/{userId}/status` | Consulter `{userId, status}` d'un client | `200`, `404` |
| `POST` | `/requests/{id}/documents` | Ajouter un document justificatif | `201`, `400`, `404`, `409` |
| `PUT` | `/requests/{id}/submit` | Soumettre pour vérification (`PENDING → UNDER_REVIEW`) | `200`, `404`, `409` |
| `PUT` | `/requests/{id}/approve` | Approuver (`reviewerId` par défaut : `agent-1`) | `200`, `404`, `409` |
| `PUT` | `/requests/{id}/reject` | Rejeter avec motif (`reason` ≥ 5 caractères) | `200`, `400`, `404`, `409` |
| `DELETE` | `/requests/{id}` | Supprimer une demande KYC | `204`, `404` |

### Format d'erreur uniforme (`GlobalExceptionHandler`)

Toutes les erreurs (métier, validation `@Valid`, paramètres invalides) retournent :
```json
{
  "timestamp": "2026-12-03T10:00:00",
  "status": 409,
  "error": "Conflict",
  "message": "Description détaillée de l'erreur",
  "path": "/api/kyc/requests"
}
```

---

## 6. Données de démonstration (`KycDataConfig`)

Au démarrage, si la collection `kyc_requests` est vide, 5 dossiers sont insérés automatiquement :
- `user-1` : `PENDING` avec 1 document `CIN`
- `user-2` : `PENDING` sans document
- `user-3` : `UNDER_REVIEW` (`CIN` + `SELFIE`)
- `user-4` : `VERIFIED` (`PASSPORT` + `PROOF_OF_ADDRESS` + `SELFIE`, validé par `agent-1`)
- `user-5` : `REJECTED` (`CIN`, rejeté par `agent-2` avec motif)

---

## 7. Démarrage et vérification

### Ordre de lancement
1. **Infrastructure Docker** (à la racine `DigiBank`) : `docker compose up -d`
2. **Eureka :** `discovery-server` (`http://localhost:8761`)
3. **Config Server :** `config-server` (`http://localhost:8888`)
4. **API Gateway :** `api-gateway` (`http://localhost:8080`)
5. **Microservice KYC :** `services/kyc-service` (`http://localhost:8082`)

### URLs utiles
- **Swagger UI :** http://localhost:8082/swagger-ui/index.html (en accès libre dans `SecurityConfig`)
- **OpenAPI JSON :** http://localhost:8082/v3/api-docs
- **Eureka Dashboard :** http://localhost:8761
- **Requêtes REST Client :** [kyc.http](kyc.http)

### Lancer les tests unitaires et Web MVC
```powershell
mvn -pl services/kyc-service test
```
- `KycServiceTest` : 8 tests unitaires (JUnit 5 + Mockito) sur création, doublon, transitions valides/invalides, utilisateur absent (`404`) et fallback `USER-SERVICE` (`503`).
- `KycControllerTest` : 4 tests `@WebMvcTest` + `MockMvc` (`201`, `404`, `400`, `503`).
