ALTER TABLE car_rental_booking DROP CONSTRAINT chk_segment;
ALTER TABLE car_rental_booking ADD CONSTRAINT chk_segment
    CHECK (
        car_segment = 'SMALL'
        OR car_segment = 'MEDIUM'
        OR car_segment = 'LARGE'
        OR car_segment = 'EXTRA_LARGE'
    );