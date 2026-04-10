DELETE FROM files;
DELETE FROM file_types;
DELETE FROM project_members;
DELETE FROM project_evaluators;
DELETE FROM project_images;
DELETE FROM projects;
DELETE FROM accounts;

INSERT INTO accounts VALUES
('ff4caa85-fe18-4dcf-a4ca-d12b89604153', 'Roberto', 'Sánchez', 'roberto.sanchez9086@alumnos.udg.mx', 'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'ROLE_ALUMNO'),
('cd58bb2e-f3ee-4305-88c0-99d3c2dd1ba5', 'Gerardo', 'Sánchez', 'gerardo.sanchez9086@alumnos.udg.mx', 'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'ROLE_ALUMNO'),
('d0ca0189-5208-438f-9af5-1ec28a59a45d', 'Manolo', 'Sánchez', 'manolo.sanchez9086@alumnos.udg.mx', 'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'ROLE_ALUMNO'),
('7689a4cc-1c31-4914-b7d8-dfa7974bda34', 'Juan', 'Pérez', 'juan.perez@udg.mx', 'https://i.pinimg.com/736x/f3/77/0a/f3770ad8e7aec218501f037a2bb93e87.jpg', 'ROLE_ADMIN'),
('4f39f2c0-0aaa-4d4b-a959-70061b2ef67b', 'Juana', 'Pérez', 'juana.perez@gmail.com', 'https://i.pinimg.com/736x/aa/32/16/aa3216fd8ddf1e7ba5b78714f5834069.jpg', 'ROLE_EVALUADOR'),
('3edee468-d53b-4b08-a249-4cdbe1f16724', 'Pepe', 'Pérez', 'pepe.perez@udg.mx', 'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'ROLE_USUARIO'),
('22b46863-92bc-40d1-ba38-5837b156ae71', 'Manuel', 'Guerra', 'manuel.guerra@udg.mx', 'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'ROLE_USUARIO');

INSERT INTO projects VALUES
(1, 'Mano Robótica', 'Dispositivo diseñado para eficientar los procesos industriales', 'Revisión', '2026A', 'ff4caa85-fe18-4dcf-a4ca-d12b89604153'),
(2, 'Viajes IA', 'Aplicación diseñado para eficientar los procesos vacacionales', 'Revisión', '2026B', 'cd58bb2e-f3ee-4305-88c0-99d3c2dd1ba5'),
(3, 'Vehículo Autónomo', 'Dispositivo diseñado para automatizar los procesos industriales', 'Revisión', '2026A', 'd0ca0189-5208-438f-9af5-1ec28a59a45d');

INSERT INTO project_images VALUES
(1, 'https://assets.rbl.ms/25564087/origin.jpg', 1),
(2, 'https://img.freepik.com/foto-gratis/paraiso-playa-tropical-palmeras-agua-turquesa_23-2151975534.jpg?semt=ais_hybrid&w=740&q=80', 2),
(3, 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSMpKAyFdKhX-9DHy4j9B6V_XKrwWvkqwnMbg&s', 3);

INSERT INTO project_evaluators VALUES
(1, '4f39f2c0-0aaa-4d4b-a959-70061b2ef67b', 1),
(2, '4f39f2c0-0aaa-4d4b-a959-70061b2ef67b', 2),
(3, '4f39f2c0-0aaa-4d4b-a959-70061b2ef67b', 3);

INSERT INTO project_members VALUES
(1, 'ff4caa85-fe18-4dcf-a4ca-d12b89604153', 1),
(2, 'cd58bb2e-f3ee-4305-88c0-99d3c2dd1ba5', 2),
(3, 'd0ca0189-5208-438f-9af5-1ec28a59a45d', 3);

INSERT INTO file_types VALUES
(1, 'Formato de registro', 'pdf'),
(2, 'Formato de avance', 'pdf'),
(3, 'Informe final', 'pdf');

INSERT INTO project_files VALUES
(1, 'https://localhost...', 'Rechazado', 1, 1),
(2, 'https://localhost...', 'Aceptado', 2, 2),
(3, 'https://localhost...', 'Pendiente', 3, 3);

INSERT INTO comments VALUES
(1, 'El proyecto incompleto y le falta originalidad.', '4f39f2c0-0aaa-4d4b-a959-70061b2ef67b', 1),
(2, 'El proyecto es inovador y soluciona problemas del mundo real, felicidades.', '4f39f2c0-0aaa-4d4b-a959-70061b2ef67b', 2),
(3, 'El proyecto cumple correctamente con los requerimientos', '4f39f2c0-0aaa-4d4b-a959-70061b2ef67b', 3);

INSERT INTO modules VALUES
(1, 'Gestión de la Tecnología de la Información'),
(2, 'Sistemas Robustos, Paralelos y Distribuidos'),
(3, 'Cómputo Flexible');

INSERT INTO project_modules VALUES
(1, 'Revisión', 1, 1),
(2, 'Rechazado', 1, 2),
(3, 'Aceptado', 1, 3),
(4, 'Aceptado', 2, 1),
(5, 'Aceptado', 2, 2),
(6, 'Aceptado', 3, 1);

INSERT INTO module_questions VALUES
(1, 'Implementa elementos de Ingeniería de Software', 2),
(2, 'Justifican adecuadamente la utilización de estándares, normas, algoritmos o metodologías', 2),
(3, 'Emplea Base de Datos y/o Estructuras de Datos', 2),
(4, 'Desmuestran dominio en el lenguaje de programación elegido', 2),
(5, 'El proyecto funciona de manera adecuada', 2);
