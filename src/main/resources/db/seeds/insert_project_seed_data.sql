-- Seed data: accounts + projects that satisfy ProjectService#createProject business rules.
--
-- Rules enforced by createProject() that this data must respect:
--   * Advisor eligibility (AccountService#isAdvisor): advisor email must end with "@academicos.udg.mx".
--   * Advisor availability (AccountSpecification#availableAdvisors): an advisor's role must be
--     "EVALUADOR" (note: role values are stored WITHOUT the "ROLE_" prefix, e.g. "EVALUADOR",
--     "ALUMNO", "ADMIN", "USUARIO" - see AccountMapper#accountToAccountDetailsDto) and the same
--     advisor cannot be assigned to two projects sharing the same presentation_semester.
--   * Presentation semester validity (ProjectService#isPresentationSemesterValid): as of the current
--     semester window (month 5-10), only "<currentYear>B" or "<nextYear>A" are valid. This seed
--     uses "2026B" and "2027A" to stay valid for the current run.
--   * A student (role "ALUMNO") can belong to at most one project (project_members.member_id is
--     UNIQUE, mirroring the "already a member of a project" check).
--   * A project can have at most 3 members (ProjectService#addProjectMember cap).
--   * createProject() always calls ProjectFileService#createDefaultProjectFiles, which creates one
--     project_files row per existing file_types row: status FALTANTE, url '' for every type except
--     "Portada" (url 'default_project.jpg'), and the row's file_type_id/project_id set accordingly.
--
-- Run after src/main/resources/db/manual/insert_accounts.sql (or independently - all ids below
-- are new and don't collide with that file).

-- ---------------------------------------------------------------------------
-- Accounts
-- ---------------------------------------------------------------------------

-- Advisors (ROLE_EVALUADOR / academicos.udg.mx email -> eligible as project advisors)
INSERT INTO accounts (id, name, lastname, email, profile_picture, role) VALUES
    ('b1d42432-d500-48ca-8b6c-8508824209e6', 'Laura',    'Torres',   'laura.torres@academicos.udg.mx',   'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'EVALUADOR'),
    ('7672a6f7-c41f-4a8d-b7df-806ac8f7fa4a', 'Carlos',   'Mendoza',  'carlos.mendoza@academicos.udg.mx', 'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'EVALUADOR'),
    ('d51971b6-44ce-4c04-947f-7970b9bd9ecb', 'Patricia', 'Leon',     'patricia.leon@academicos.udg.mx',  'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'EVALUADOR'),
    ('255a81cc-581c-472f-8c42-337265ea04e1', 'Diana',    'Ruiz',     'diana.ruiz@academicos.udg.mx',     'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'EVALUADOR');
-- Note: Diana Ruiz is intentionally left without an assigned project below, so she remains
-- returned by AccountSpecification#availableAdvisors for every presentation semester.

-- Students (ROLE_ALUMNO)
INSERT INTO accounts (id, name, lastname, email, profile_picture, role) VALUES
    ('d856f2e3-0688-446d-9524-0c07b55c3b5e', 'Ana',    'Ramirez',  'ana.ramirez@alumnos.udg.mx',    'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'ALUMNO'),
    ('8f611255-6fd4-4985-8198-4b6ef25784f0', 'Luis',   'Ortega',   'luis.ortega@alumnos.udg.mx',    'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'ALUMNO'),
    ('60c515d5-b6f1-4000-8bbe-c30941a7c737', 'Sofia',  'Castillo', 'sofia.castillo@alumnos.udg.mx', 'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'ALUMNO'),
    ('a989bc9b-0979-4846-85e2-d3c7aa90e26c', 'Jorge',  'Delgado',  'jorge.delgado@alumnos.udg.mx',  'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'ALUMNO'),
    ('bfb70e5d-fcb5-4fee-a564-d691bf8966f1', 'Marina', 'Flores',   'marina.flores@alumnos.udg.mx',  'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'ALUMNO'),
    ('75c548ea-c59a-4ac2-ac8e-1aa619f7c290', 'Diego',  'Herrera',  'diego.herrera@alumnos.udg.mx',  'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'ALUMNO'),
    ('7ef29e2a-acb2-45ae-9c60-97660dfdb089', 'Paola',  'Vega',     'paola.vega@alumnos.udg.mx',     'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'ALUMNO');
-- Note: Paola Vega is intentionally left without a project membership, so she remains
-- returned by AccountSpecification#availableMembers.

-- Admin and plain user accounts
INSERT INTO accounts (id, name, lastname, email, profile_picture, role) VALUES
    ('211793b6-edf4-4478-adbf-0ebacf0fc669', 'Fernando', 'Salas', 'fernando.salas@udg.mx', 'https://i.pinimg.com/736x/f3/77/0a/f3770ad8e7aec218501f037a2bb93e87.jpg', 'ADMIN'),
    ('6fea0e07-dc37-480f-b12c-89864f78537b', 'Ricardo',  'Nunez', 'ricardo.nunez@udg.mx',  'https://i.pinimg.com/564x/bd/cc/de/bdccde33dea7c9e549b325635d2c432e.jpg', 'USUARIO');

-- ---------------------------------------------------------------------------
-- Projects
-- ---------------------------------------------------------------------------
-- Every project below is created with status REVISION, matching
-- ProjectMapper#createProjectDtoToProject (createProject() always starts a project in REVISION;
-- ACEPTADO/RECHAZADO are only reachable later via updateProject() by an ADMIN).

-- presentation_semesters: projects reference these by id (ProjectService#createProject
-- find-or-creates one per semester code; seeded here directly since the values are known upfront).
-- The `date` (the actual calendar presentation day) is admin-assigned later via
-- PresentationSemesterController and is left NULL for both semesters below.
INSERT INTO presentation_semesters (semester)
SELECT * FROM (VALUES ('2026B'), ('2027A')) AS v(semester)
WHERE NOT EXISTS (SELECT 1 FROM presentation_semesters);

INSERT INTO projects (name, description, status, presentation_semester_id, advisor_id)
SELECT v.name, v.description, v.status, ps.id, v.advisor_id
FROM (VALUES
    ('Sistema de Gestion de Biblioteca',
     'Plataforma web para administrar prestamos, devoluciones y catalogo de una biblioteca universitaria.',
     'REVISION', '2026B', 'b1d42432-d500-48ca-8b6c-8508824209e6'),
    ('Plataforma de Monitoreo Ambiental IoT',
     'Recoleccion y visualizacion en tiempo real de datos de sensores ambientales distribuidos en el campus.',
     'REVISION', '2027A', '7672a6f7-c41f-4a8d-b7df-806ac8f7fa4a'),
    ('Aplicacion de Telemedicina Rural',
     'Aplicacion movil para conectar pacientes de comunidades rurales con personal medico via videoconsulta.',
     'REVISION', '2026B', 'd51971b6-44ce-4c04-947f-7970b9bd9ecb')
) AS v(name, description, status, semester, advisor_id)
JOIN presentation_semesters ps ON ps.semester = v.semester;

-- ---------------------------------------------------------------------------
-- Project members
-- ---------------------------------------------------------------------------
-- Resolved by project name since `projects.id` is an IDENTITY column whose generated
-- values aren't known ahead of time. Each student appears in exactly one project
-- (project_members.member_id is UNIQUE) and no project exceeds the 3-member cap.

INSERT INTO project_members (member_id, project_id)
SELECT v.member_id, p.id
FROM (VALUES
    ('d856f2e3-0688-446d-9524-0c07b55c3b5e', 'Sistema de Gestion de Biblioteca'),
    ('8f611255-6fd4-4985-8198-4b6ef25784f0', 'Sistema de Gestion de Biblioteca'),
    ('60c515d5-b6f1-4000-8bbe-c30941a7c737', 'Sistema de Gestion de Biblioteca'),
    ('a989bc9b-0979-4846-85e2-d3c7aa90e26c', 'Plataforma de Monitoreo Ambiental IoT'),
    ('bfb70e5d-fcb5-4fee-a564-d691bf8966f1', 'Plataforma de Monitoreo Ambiental IoT'),
    ('75c548ea-c59a-4ac2-ac8e-1aa619f7c290', 'Aplicacion de Telemedicina Rural')
) AS v(member_id, project_name)
JOIN projects p ON p.name = v.project_name;

-- ---------------------------------------------------------------------------
-- File types
-- ---------------------------------------------------------------------------
-- Global reference data (mirrors what ProjectFileService#createDefaultProjectFiles iterates over
-- for every project). Guarded so re-running this script doesn't duplicate file_types and, in turn,
-- doesn't skew the default file set every future createProject() call would generate.

INSERT INTO file_types (name, format)
SELECT * FROM (VALUES
    ('Portada',              'image/jpeg'),
    ('Documento de Proyecto', 'application/pdf'),
    ('Presentacion',         'application/pdf'),
    ('Carta de Aceptacion',  'application/pdf')
) AS v(name, format)
WHERE NOT EXISTS (SELECT 1 FROM file_types);

-- ---------------------------------------------------------------------------
-- Project files
-- ---------------------------------------------------------------------------
-- One row per (project, file_type) combination, replicating
-- ProjectFileService#createDefaultProjectFiles: status FALTANTE for every file, url defaulted to
-- 'default_project.jpg' for the "Portada" type and '' for every other type.

INSERT INTO project_files (url, status, file_type_id, project_id)
SELECT
    CASE WHEN ft.name = 'Portada' THEN 'default_project.jpg' ELSE '' END,
    'FALTANTE',
    ft.id,
    p.id
FROM projects p
CROSS JOIN file_types ft
WHERE p.name IN (
    'Sistema de Gestion de Biblioteca',
    'Plataforma de Monitoreo Ambiental IoT',
    'Aplicacion de Telemedicina Rural'
);
