package com.digibank.transaction.domain.enums;

public enum ValidationType {
    SAME_ACCOUNT,     // source and target must be different
    ACCOUNT_STATUS,   // both accounts must be active (Bank Account)
    BALANCE_CHECK,    // source account has enough money (Bank Account)
    DAILY_LIMIT       // daily transfer limit not exceeded (local rule)
}
