CREATE TABLE restaurant_tables (
    id            uuid        NOT NULL DEFAULT gen_random_uuid(),
    restaurant_id uuid        NOT NULL,
    number        integer     NOT NULL,
    capacity      integer     NOT NULL,
    zone          varchar(20) NOT NULL,
    CONSTRAINT pk_restaurant_tables PRIMARY KEY (id),
    CONSTRAINT fk_restaurant_tables_restaurant FOREIGN KEY (restaurant_id) REFERENCES restaurants (id),
    CONSTRAINT uq_restaurant_tables_restaurant_number UNIQUE (restaurant_id, number),
    CONSTRAINT chk_restaurant_tables_number_positive CHECK (number > 0),
    CONSTRAINT chk_restaurant_tables_capacity_positive CHECK (capacity > 0),
    CONSTRAINT chk_restaurant_tables_zone CHECK (zone IN ('INDOOR', 'TERRACE'))
);
