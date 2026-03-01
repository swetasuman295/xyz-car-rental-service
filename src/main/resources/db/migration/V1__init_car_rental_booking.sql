
CREATE TABLE IF NOT EXISTS car_rental_booking (
    booking_id      UUID            NOT NULL,
    license_number  VARCHAR(20)     NOT NULL,
    customer_name   VARCHAR(100)    NOT NULL,
    age             INTEGER         NOT NULL,
    start_date      DATE            NOT NULL,
    end_date        DATE            NOT NULL,
    car_segment     VARCHAR(20)     NOT NULL,
    rental_price    NUMERIC(10, 2)  NOT NULL,
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_car_rental_booking  PRIMARY KEY (booking_id),
    CONSTRAINT chk_segment            CHECK (car_segment IN ('SMALL', 'MEDIUM', 'LARGE', 'EXTRA_LARGE')),
    CONSTRAINT chk_dates              CHECK (end_date > start_date),
    CONSTRAINT chk_age                CHECK (age >= 18 AND age <= 120),
    CONSTRAINT chk_rental_price       CHECK (rental_price > 0)
);

CREATE INDEX IF NOT EXISTS idx_booking_license_number ON car_rental_booking (license_number);
CREATE INDEX IF NOT EXISTS idx_booking_created_at     ON car_rental_booking (created_at);
