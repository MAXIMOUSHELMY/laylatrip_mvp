CREATE TABLE flight_offer_users (

    flight_offer_id BIGINT NOT NULL
        REFERENCES flight_offers(id) ON DELETE CASCADE,

    user_id BIGINT NOT NULL
        REFERENCES users(id) ON DELETE CASCADE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (flight_offer_id, user_id)
);

CREATE INDEX idx_flight_offer_users_user_id
ON flight_offer_users(user_id);