CREATE SEQUENCE evento_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE organizador_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE sequence_participante START WITH 1 INCREMENT BY 1;

CREATE TABLE organizador (
    id BIGINT PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL UNIQUE
);
CREATE TABLE evento (
    id BIGINT PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL UNIQUE,
    descripcion VARCHAR(500) NOT NULL,
    tipo VARCHAR(30) NOT NULL,
    fecha_inicio TIMESTAMP(6),
    fecha_fin TIMESTAMP(6),
    organizador_id BIGINT REFERENCES organizador(id)
);
CREATE TABLE participante (
    id BIGINT PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    usuario VARCHAR(15) NOT NULL UNIQUE,
    contrasenia VARCHAR(255) NOT NULL,
    evento_id BIGINT NOT NULL REFERENCES evento(id)
);
CREATE INDEX evento_organizador_idx ON evento (organizador_id);
CREATE INDEX participante_evento_idx ON participante (evento_id);
