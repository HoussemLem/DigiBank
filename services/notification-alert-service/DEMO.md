# Scénario de démonstration — Notification & Alert Service

Validation préliminaire : **CRUD**, **Eureka**, **API Gateway**, le tout intégré sur une seule machine.
Durée visée : 8 à 10 minutes, questions comprises.

---

## 0. La veille : préparation (à faire avant la séance)

### Démarrage, dans cet ordre

1. **Libérer le port 8080** (Oracle XE l'occupe sur ce PC). Dans un PowerShell **administrateur** :
   ```powershell
   Stop-Service OracleXETNSListener
   ```
2. **Infrastructure** : Docker Desktop lancé, puis à la racine du projet :
   ```powershell
   docker compose up -d
   ```
   Attendre environ 1 minute que Keycloak soit prêt.
3. **Spring**, dans IntelliJ (bouton ▶ de chaque classe) :
   `DiscoveryServerApplication` (8761) → `ConfigServerApplication` (8888) → `GatewayApplication` (8080)
   → `NotificationAlertServiceApplication` (8087), puis les services des autres membres du groupe.

### Vérifications (2 minutes)

| Vérification | Résultat attendu |
|---|---|
| http://localhost:8761 | `API-GATEWAY`, `CONFIG-SERVER`, `NOTIFICATION-ALERT-SERVICE` (et les autres services) en **UP** |
| http://localhost:8888/api-gateway/default | `propertySources` **non vide** (le Config Server lit bien `config-repo`) |
| http://localhost:8080/actuator/health | `{"status":"UP"}` (le gateway tourne) |
| http://localhost:8087/actuator/health | `{"status":"UP"}` (le service tourne) |

### Outils

- **Postman** : importer `postman_collection.json`. La variable `baseUrl` vaut déjà `http://localhost:8080`, donc tout passe par le gateway. Lancer le dossier **0. Authentication** (bouton *Run*).
- **Console de test** (optionnelle, plus visuelle) : `cd services/notification-alert-service/test-ui`, puis `npm run dev`. Ouvrir http://localhost:3000 et cliquer *Sign in all demo users*.

### Données de test

- **Utilisateurs Keycloak** (mot de passe = nom d'utilisateur) : `client1` (CLIENT), `agent1` (BANK_AGENT), `admin1` (ADMINISTRATOR).
- **Modèles** : 10 modèles chargés automatiquement par `data.sql` (`LOAN_APPROVED`, `PAYMENT_SUCCESS`, `FRAUD_SUSPECTED`…).
- **Partir d'une boîte vide** (optionnel) : dans pgAdmin (http://localhost:5050), base `notification_db`, exécuter
  `TRUNCATE notification_deliveries, notifications, notification_preferences;`
  Les modèles sont conservés.

---

## 1. Architecture (30 s, à dire en introduction)

```
Postman / React (:3000)
   │  1. login           ┌──────────────┐
   ├────────────────────►│ Keycloak 8180│  → jeton JWT (rôles CLIENT / BANK_AGENT / ADMINISTRATOR)
   │                     └──────────────┘
   │  2. requête + JWT   ┌───────────────────┐   3. "où est notification-alert-service ?"   ┌──────────────┐
   └────────────────────►│ API Gateway 8080  │──────────────────────────────────────────────►│ Eureka 8761  │
                         │ vérifie le JWT,   │◄──────────────────────────────────────────────│              │
                         │ route /api/notif… │        localhost:8087                         └──────────────┘
                         └─────────┬─────────┘
                                   │ 4. lb://notification-alert-service
                         ┌─────────▼─────────────────┐      ┌───────────────────┐
                         │ notification-alert-service│─────►│ PostgreSQL        │
                         │ 8087 (rôles, métier)      │      │ notification_db   │
                         └─────────▲─────────────────┘      └───────────────────┘
                                   │ Kafka : loan-approved, notification-requests, payment-failed, anomaly-detected
                         (config au démarrage : Config Server 8888 → config-repo/)
```

---

## 2. Eureka (1 min)

1. Ouvrir **http://localhost:8761** et montrer `NOTIFICATION-ALERT-SERVICE` en **UP**, enregistré en `localhost:8087`.
2. Expliquer :
   - Au démarrage, le service s'enregistre lui-même (client Eureka) puis envoie un battement toutes les 30 s.
   - Le gateway ne connaît **aucune adresse en dur**. Il demande à Eureka où se trouve `notification-alert-service` (`uri: lb://notification-alert-service`).
   - On peut lancer plusieurs instances : le gateway répartit la charge entre elles.

---

## 3. API Gateway (2 min)

Fichier de routes : `api-gateway/src/main/resources/application.yml`, route `/api/notifications/**` → `lb://notification-alert-service`.

| # | Action dans Postman | Résultat | Ce que ça montre |
|---|---|---|---|
| 1 | *3. Notifications → Client: unread count*, onglet **Authorization → No Auth**, Send | **401** | Le gateway refuse toute requête sans jeton valide |
| 2 | Remettre l'en-tête `Authorization: Bearer {{clientToken}}`, Send | **200** `{"unreadCount": …}` | Jeton vérifié par le gateway, requête routée via Eureka |
| 3 | *Agent: send LOAN_APPROVED…*, mais en remplaçant `{{agentToken}}` par `{{clientToken}}` | **403** | Le gateway authentifie, le **service autorise** : seul un agent ou un admin peut envoyer |
| 4 | (Console de test) cocher *Show live polling* dans le Request log | appels vers `/api/...` | Tout passe par `:8080`. CORS est autorisé pour `http://localhost:3000` (le front React) |

---

## 4. CRUD (3 min)

Tous les appels passent par `http://localhost:8080`.

### Modèles de notification (admin)
| Requête Postman | Résultat |
|---|---|
| *1. Templates → Create template PAYMENT_SUCCESS / EMAIL* | **201**, `version: 1` |
| *List templates* / *Get templates by code* | **200**, le modèle apparaît |
| *Update template (version +1)* | **200**, `version: 2` (le texte a changé, donc la version augmente) |
| *Preview template* | Le texte rendu avec les variables, sans rien envoyer |
| *Deactivate* / *Activate template* | `active: false` / `true` |

### Notifications
| Requête Postman | Résultat |
|---|---|
| *3. Notifications → Agent: send LOAN_APPROVED to client1* | **201**, titre « Prêt approuvé », statut `COMPLETED` |
| *Client: my notifications* / *Client: get notification* | **200**, la notification apparaît dans la boîte du client |
| *Client: deliveries of the notification* | `IN_APP = DELIVERED`, `EMAIL = SENT` |
| *Admin: update notification* | **200**, titre corrigé |
| *Client: delete notification* | **204** |

### Préférences (client)
| Requête Postman | Résultat |
|---|---|
| *2. Preferences → Enable SMS for LOAN (create or update)* | **201** la 1re fois, **200** ensuite |
| *Effective preferences* | 28 cases (7 types × 4 canaux), LOAN/SMS `explicit: true` |
| *Update preference* / *Disable preference* | **200** |
| *Delete preference (back to default)* | **204** |

### Alert cases (agent / admin)

Les alertes sont des dossiers de risque séparés des notifications client. Dans l'application, ouvrir **Alert review** (agent) ou **Banking alerts** (admin) : créer une alerte, modifier ses détails, l'accuser réception pour l'assigner à soi, la résoudre avec une note, la rouvrir ou la supprimer. L'API CRUD est `GET/POST /api/alerts`, `GET/PUT/DELETE /api/alerts/{id}`; les actions de suivi utilisent `PATCH /api/alerts/{id}/acknowledge`, `/resolve` et `/reopen`.

Le service reçoit `payment-failed` depuis le service de paiement. Les paiements refusés créent un dossier automatiquement; un montant au-dessus de `HIGH_VALUE_PAYMENT_THRESHOLD` (5000 TND par défaut) est classé HIGH, sinon MEDIUM. Il écoute aussi `anomaly-detected` pour les signaux de risque publiés par un service qui les détecte. Les événements qui fournissent un `eventId` sont dédupliqués.

---

## 5. Métier avancé (bonus, s'il reste du temps, 2 min)

| Démo | Comment | Ce qu'on explique |
|---|---|---|
| **Idempotence** | *Agent: same event again* → **même `id`** | Clé `sourceService:sourceEventId` unique en base : un événement Kafka reçu deux fois ne crée pas deux notifications |
| **Alerte CRITICAL** | Désactiver FRAUD/EMAIL, puis *Agent: CRITICAL fraud alert* → l'email part quand même | Une alerte de fraude ou de sécurité ne peut pas être coupée par le client |
| **Échec et relance** | Console → *Send* → preset *Delivery failure*, puis *Requeue* | Échec définitif (adresse invalide) ou temporaire (relance automatique 30 s, 60 s, 120 s, 3 tentatives au maximum) |
| **Statistiques** | *4. Admin → Statistics* | Compteurs par statut de notification et de livraison |

---

## 6. Questions probables : réponses courtes

- **Pourquoi 4 entités et pas 5 ?** Les informations de relance (`attemptsCount`, `maxAttempts`, `nextRetryAt`, `lastError`) sont dans `NotificationDelivery`. Une table `DeliveryAttempt` n'apporte rien pour une relance classique.
- **Pourquoi copier le titre et le message dans `Notification` ?** Modifier ou supprimer un modèle ne change pas ce que le client a déjà reçu : l'historique reste exact.
- **Pourquoi des UUID ?** L'identifiant utilisateur est le `sub` du jeton Keycloak, déjà un UUID. Aucun identifiant n'est devinable ou séquentiel.
- **Pourquoi le gateway ne vérifie-t-il pas les rôles ?** Il **authentifie** (jeton valide), chaque service **autorise** (`@PreAuthorize`), car c'est lui qui connaît ses règles. Exemple : le client ne peut lire que ses propres notifications.
- **Pourquoi Eureka ?** Pas d'adresses en dur, plusieurs instances possibles, répartition de charge par le gateway (`lb://`).
- **Pourquoi le Config Server ?** La configuration commune (Keycloak, Kafka, Eureka) est centralisée dans `config-repo/`. Chaque service garde une configuration locale de secours.
- **Comment éviter qu'un SMS parte deux fois ?** Chaque envoi verrouille la ligne de livraison en base (`SELECT … FOR UPDATE`), donc la relance automatique et un envoi manuel ne peuvent pas envoyer la même livraison en parallèle.
- **Les emails et SMS sont-ils vraiment envoyés ?** Non, les fournisseurs sont simulés : l'infrastructure n'a ni SMTP ni passerelle SMS. Chaque canal implémente `NotificationSender` : on le remplace par JavaMailSender, Twilio ou Firebase sans toucher au reste.
- **Comment les autres services déclenchent-ils une notification ?** Par Kafka : `loan-approved` (service prêts) ou le topic générique `notification-requests`. Le JSON est lu comme texte, donc aucune dépendance aux classes Java des autres services.

### Rôles par endpoint

| Endpoint | CLIENT | BANK_AGENT | ADMINISTRATOR |
|---|---|---|---|
| `GET /my`, `/my/unread-count`, `PATCH /{id}/read` | ✓ (les siennes) | ✓ | ✓ |
| `POST /api/notifications` (envoyer) | ✗ | ✓ | ✓ |
| `GET /api/notifications` (toutes) | ✗ | ✓ | ✓ |
| `PUT /{id}` (corriger) | ✗ | ✗ | ✓ |
| `DELETE /{id}` | ✓ (les siennes) | ✗ | ✓ |
| Préférences | ✓ (les siennes) | lecture d'un client | ✓ |
| Modèles : lecture / écriture | ✗ / ✗ | ✓ / ✗ | ✓ / ✓ |
| `/admin/**` (stats, relances) | ✗ | ✗ | ✓ |

---

## 7. Plan B

| Problème | Solution |
|---|---|
| **401** partout dans Postman | Les jetons durent 5 minutes : relancer le dossier **0. Authentication** |
| Le gateway ne démarre pas (port 8080 occupé) | `Stop-Service OracleXETNSListener` (administrateur) |
| Le gateway répond **503** | Le service n'est pas (encore) dans Eureka : attendre 30 s ou vérifier http://localhost:8761 |
| Keycloak ne répond pas | `docker compose up -d`, puis attendre 1 minute |
| Le gateway ne démarre pas du tout | En dernier recours, `baseUrl = http://localhost:8087` montre le CRUD en direct (mais pas l'architecture) |
