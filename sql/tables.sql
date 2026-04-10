DROP TABLE comments;
DROP TABLE project_files;
DROP TABLE files_types;
DROP TABLE project_members;
DROP TABLE project_images;
DROP TABLE projects;
DROP TABLE accounts;
DROP TABLE modules;

CREATE TABLE accounts(
    id TEXT PRIMARY KEY,
    name TEXT,
    lastname TEXT,
    email TEXT,
    profile_picture TEXT,
    role TEXT
);

CREATE TABLE projects(
    id INTEGER PRIMARY KEY,
    name TEXT,
    description TEXT,
    status TEXT,
    presentation_date TEXT,
    advisor_id TEXT,

    CONSTRAINT fk_projects_advisor
        FOREIGN KEY (advisor_id)
        REFERENCES accounts(id)
);

CREATE TABLE project_images(
    id INTEGER PRIMARY KEY,
    url TEXT,
    project_id INTEGER,

    CONSTRAINT fk_project_images_projects
        FOREIGN KEY (project_id)
        REFERENCES projects(id)
);

CREATE TABLE project_evaluators(
    id INTEGER PRIMARY KEY,
    evaluator_id TEXT,
    project_id INTEGER,

    CONSTRAINT fk_project_evaluators_evaluator
        FOREIGN KEY (evaluator_id)
        REFERENCES accounts(id),
    CONSTRAINT fk_project_evaluators_project
        FOREIGN KEY (project_id)
        REFERENCES projects(id)
);

CREATE table project_members(
    id INTEGER,
    member_id TEXT UNIQUE,
    project_id INTEGER,

    CONSTRAINT fk_project_members_member
        FOREIGN KEY (member_id)
        REFERENCES accounts(id),
    CONSTRAINT fk_project_members_project
        FOREIGN KEY (project_id)
        REFERENCES projects(id)
);

CREATE table file_types(
    id INTEGER PRIMARY KEY,
    name TEXT,
    format TEXT
);

CREATE TABLE project_files(
    id INTEGER PRIMARY KEY,
    link TEXT,
    status TEXT,
    file_type_id INTEGER,
    project_id INTEGER,

   CONSTRAINT fk_project_files_file_type
       FOREIGN KEY (file_type_id)
        REFERENCES file_types(id),
   CONSTRAINT fk_project_files_project
        FOREIGN KEY (project_id)
        REFERENCES projects(id)
);

CREATE TABLE comments(
    id INTEGER PRIMARY KEY,
    content TEXT,
    sender_id TEXT,
    project_id INTEGER,

    CONSTRAINT fk_comments_account
        FOREIGN KEY (sender_id)
        REFERENCES accounts(id),
    CONSTRAINT fk_comments_project
        FOREIGN KEY (project_id)
        REFERENCES projects(id)
);

CREATE TABLE modules(
    id INTEGER PRIMARY KEY,
    name TEXT
);

CREATE TABLE project_modules(
    id INTEGER PRIMARY KEY,
    status TEXT,
    project_id INTEGER,
    module_id INTEGER,

    CONSTRAINT fk_project_modules_project
        FOREIGN KEY (project_id)
        REFERENCES projects(id),
    CONSTRAINT fk_project_modules_module
        FOREIGN KEY (module_id)
            REFERENCES modules(id)
);

CREATE TABLE module_questions(
    id INTEGER PRIMARY KEY,
    question TEXT,
    module_id INTEGER
);
