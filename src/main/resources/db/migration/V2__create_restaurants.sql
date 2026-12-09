CREATE TABLE restaurants (
    id                    uuid         NOT NULL DEFAULT gen_random_uuid(),
    name                  varchar(120) NOT NULL,
    address               varchar(255) NOT NULL,
    timezone              varchar(64)  NOT NULL DEFAULT 'Europe/Lisbon',
    meal_duration_minutes integer      NOT NULL,
    CONSTRAINT pk_restaurants PRIMARY KEY (id),
    CONSTRAINT chk_restaurants_meal_duration_positive CHECK (meal_duration_minutes > 0)
);
