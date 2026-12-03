-- ==========================================================
-- DigiBank - Seed templates for notification_db (PostgreSQL)
-- Tables are created by Hibernate (ddl-auto) before this script runs.
-- Placeholders: {{name}} is replaced by the event / request variables.
-- ==========================================================

INSERT INTO notification_templates (id, code, notification_type, channel, subject, body, language, active, version)
VALUES
    (gen_random_uuid(), 'LOAN_APPROVED', 'LOAN', 'IN_APP', 'Prêt approuvé',
     'Bonne nouvelle ! Votre prêt {{contractNumber}} d''un montant de {{amount}} a été approuvé. Les fonds seront versés sur votre compte.', 'fr', TRUE, 1),
    (gen_random_uuid(), 'LOAN_APPROVED', 'LOAN', 'EMAIL', 'DigiBank - Votre prêt est approuvé',
     E'Bonjour,\n\nVotre demande de prêt (référence {{reference}}) a été approuvée.\nContrat : {{contractNumber}}\nMontant : {{amount}}\n\nL''équipe DigiBank', 'fr', TRUE, 1),
    (gen_random_uuid(), 'LOAN_APPROVED', 'LOAN', 'IN_APP', 'Loan approved',
     'Good news! Your loan {{contractNumber}} of {{amount}} has been approved.', 'en', TRUE, 1),
    (gen_random_uuid(), 'PAYMENT_SUCCESS', 'PAYMENT', 'IN_APP', 'Paiement effectué',
     'Votre paiement de {{amount}} chez {{merchant}} a été effectué avec succès.', 'fr', TRUE, 1),
    (gen_random_uuid(), 'TRANSACTION_COMPLETED', 'TRANSACTION', 'IN_APP', 'Virement effectué',
     'Votre virement {{reference}} de {{amount}} a été exécuté.', 'fr', TRUE, 1),
    (gen_random_uuid(), 'TRANSACTION_FAILED', 'TRANSACTION', 'IN_APP', 'Échec du virement',
     'Votre virement {{reference}} de {{amount}} n''a pas pu être exécuté : {{reason}}.', 'fr', TRUE, 1),
    (gen_random_uuid(), 'KYC_VERIFIED', 'ACCOUNT', 'IN_APP', 'Identité vérifiée',
     'Votre dossier KYC a été validé. Vous avez maintenant accès à tous les services DigiBank.', 'fr', TRUE, 1),
    (gen_random_uuid(), 'NEW_DEVICE_LOGIN', 'SECURITY', 'IN_APP', 'Nouvelle connexion détectée',
     'Une connexion à votre compte a eu lieu depuis {{device}} le {{date}}. Si ce n''est pas vous, contactez immédiatement votre conseiller.', 'fr', TRUE, 1),
    (gen_random_uuid(), 'FRAUD_SUSPECTED', 'FRAUD', 'IN_APP', 'Alerte : opération suspecte',
     'Une opération inhabituelle de {{amount}} a été détectée sur votre compte. Votre carte a été bloquée par précaution.', 'fr', TRUE, 1),
    (gen_random_uuid(), 'FRAUD_SUSPECTED', 'FRAUD', 'SMS', 'DigiBank alerte fraude',
     'DigiBank : operation suspecte de {{amount}} detectee. Carte bloquee par precaution. Contactez-nous.', 'fr', TRUE, 1)
ON CONFLICT (code, channel, language) DO NOTHING;
