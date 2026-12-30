-- marcas e modelos novos; o catálogo do execution service usa os ids nesta ordem
INSERT INTO marca (nome) VALUES ('Jeep');
INSERT INTO marca (nome) VALUES ('Peugeot');
INSERT INTO marca (nome) VALUES ('Citroën');
INSERT INTO marca (nome) VALUES ('Mitsubishi');
INSERT INTO marca (nome) VALUES ('Kia');
INSERT INTO marca (nome) VALUES ('Caoa Chery');

INSERT INTO modelo (nome, marca_id) VALUES ('Etios', (SELECT id FROM marca WHERE nome = 'Toyota'));
INSERT INTO modelo (nome, marca_id) VALUES ('Corolla Cross', (SELECT id FROM marca WHERE nome = 'Toyota'));

INSERT INTO modelo (nome, marca_id) VALUES ('City', (SELECT id FROM marca WHERE nome = 'Honda'));

INSERT INTO modelo (nome, marca_id) VALUES ('Voyage', (SELECT id FROM marca WHERE nome = 'Volkswagen'));
INSERT INTO modelo (nome, marca_id) VALUES ('Saveiro', (SELECT id FROM marca WHERE nome = 'Volkswagen'));
INSERT INTO modelo (nome, marca_id) VALUES ('Fox', (SELECT id FROM marca WHERE nome = 'Volkswagen'));
INSERT INTO modelo (nome, marca_id) VALUES ('Virtus', (SELECT id FROM marca WHERE nome = 'Volkswagen'));
INSERT INTO modelo (nome, marca_id) VALUES ('T-Cross', (SELECT id FROM marca WHERE nome = 'Volkswagen'));
INSERT INTO modelo (nome, marca_id) VALUES ('Nivus', (SELECT id FROM marca WHERE nome = 'Volkswagen'));

INSERT INTO modelo (nome, marca_id) VALUES ('Celta', (SELECT id FROM marca WHERE nome = 'Chevrolet'));
INSERT INTO modelo (nome, marca_id) VALUES ('Prisma', (SELECT id FROM marca WHERE nome = 'Chevrolet'));
INSERT INTO modelo (nome, marca_id) VALUES ('Cruze', (SELECT id FROM marca WHERE nome = 'Chevrolet'));
INSERT INTO modelo (nome, marca_id) VALUES ('Spin', (SELECT id FROM marca WHERE nome = 'Chevrolet'));

INSERT INTO modelo (nome, marca_id) VALUES ('Fiesta', (SELECT id FROM marca WHERE nome = 'Ford'));
INSERT INTO modelo (nome, marca_id) VALUES ('Focus', (SELECT id FROM marca WHERE nome = 'Ford'));

INSERT INTO modelo (nome, marca_id) VALUES ('Uno', (SELECT id FROM marca WHERE nome = 'Fiat'));
INSERT INTO modelo (nome, marca_id) VALUES ('Palio', (SELECT id FROM marca WHERE nome = 'Fiat'));
INSERT INTO modelo (nome, marca_id) VALUES ('Siena', (SELECT id FROM marca WHERE nome = 'Fiat'));
INSERT INTO modelo (nome, marca_id) VALUES ('Mobi', (SELECT id FROM marca WHERE nome = 'Fiat'));
INSERT INTO modelo (nome, marca_id) VALUES ('Cronos', (SELECT id FROM marca WHERE nome = 'Fiat'));
INSERT INTO modelo (nome, marca_id) VALUES ('Toro', (SELECT id FROM marca WHERE nome = 'Fiat'));

INSERT INTO modelo (nome, marca_id) VALUES ('Logan', (SELECT id FROM marca WHERE nome = 'Renault'));
INSERT INTO modelo (nome, marca_id) VALUES ('Captur', (SELECT id FROM marca WHERE nome = 'Renault'));

INSERT INTO modelo (nome, marca_id) VALUES ('March', (SELECT id FROM marca WHERE nome = 'Nissan'));

INSERT INTO modelo (nome, marca_id) VALUES ('Renegade', (SELECT id FROM marca WHERE nome = 'Jeep'));
INSERT INTO modelo (nome, marca_id) VALUES ('Compass', (SELECT id FROM marca WHERE nome = 'Jeep'));

INSERT INTO modelo (nome, marca_id) VALUES ('208', (SELECT id FROM marca WHERE nome = 'Peugeot'));
INSERT INTO modelo (nome, marca_id) VALUES ('2008', (SELECT id FROM marca WHERE nome = 'Peugeot'));

INSERT INTO modelo (nome, marca_id) VALUES ('C3', (SELECT id FROM marca WHERE nome = 'Citroën'));

INSERT INTO modelo (nome, marca_id) VALUES ('L200', (SELECT id FROM marca WHERE nome = 'Mitsubishi'));

INSERT INTO modelo (nome, marca_id) VALUES ('Sportage', (SELECT id FROM marca WHERE nome = 'Kia'));

INSERT INTO modelo (nome, marca_id) VALUES ('Tiggo 5x', (SELECT id FROM marca WHERE nome = 'Caoa Chery'));
