# DigiBank — présentation finale

## 1. Le projet

- Application de banque digitale avec des espaces distincts pour clients, agents et administrateurs.
- Les clients peuvent gérer leurs comptes, transferts, cartes, prêts et vérification d'identité.
- Objectif de la démo : suivre une opération complète et montrer les services qui y participent.

## 2. Architecture

- Spring Cloud Gateway pour les appels du navigateur.
- Eureka pour l'enregistrement et la découverte des services.
- Keycloak pour la connexion et les rôles `CLIENT`, `BANK_AGENT` et `ADMINISTRATOR`.
- Une base dédiée par service ; OpenFeign pour les appels synchrones et Kafka pour les événements.
- Afficher `docs/diagrams/architecture.md`.

## 3. Démonstration du parcours client

1. Se connecter comme `client1` et montrer ses comptes.
2. Ouvrir une vérification d'identité et transmettre les pièces.
3. Se connecter comme `agent1`, examiner la demande et l'approuver.
4. Revenir au client et lancer un transfert vers le compte de `client2`.
5. Montrer la validation, l'exécution, les deux soldes et la notification reçue par `client2`.

## 4. Sécurité et services

- Sans jeton, un endpoint protégé renvoie `401`.
- Avec un jeton CLIENT sur un endpoint réservé à l'administrateur, l'API renvoie `403`.
- Montrer les services enregistrés dans Eureka.
- Arrêter le Transaction Service, illustrer le message de service indisponible, puis le redémarrer.

## 5. Choix techniques et limites connues

- Le Gateway est la seule entrée API du frontend. Les services restent responsables de leurs règles métier et autorisations.
- Les mouvements d'argent passent par le Bank Account Service. Le transfert tente une compensation si le crédit du destinataire échoue.
- Le service partagé est l'assistant bancaire, intégré au frontend et basé sur Spring AI/Gemini. La clé Gemini est fournie par variable d'environnement.
- Les services Java et leurs bases tournent dans Docker Compose. Le premier démarrage construit les images et prend davantage de temps.

## 6. Questions

Chaque étudiant ouvre son microservice, explique une règle métier, sa base, son rôle dans Eureka/Gateway/Keycloak, puis montre une API dans Swagger UI via le Gateway.
