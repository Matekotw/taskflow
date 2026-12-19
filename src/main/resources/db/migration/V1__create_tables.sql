CREATE TABLE users (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username   VARCHAR(50)  NOT NULL UNIQUE,
    email      VARCHAR(100) NOT NULL UNIQUE,
    password   VARCHAR(100) NOT NULL,
    created_at TIMESTAMP    NOT NULL
);

CREATE TABLE projects (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100)  NOT NULL,
    description VARCHAR(1000),
    created_at  TIMESTAMP     NOT NULL,
    owner_id    BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE project_members (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    project_id BIGINT      NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    user_id    BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role       VARCHAR(20) NOT NULL,
    UNIQUE (project_id, user_id)
);

CREATE TABLE tasks (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title            VARCHAR(200)  NOT NULL,
    description      VARCHAR(1000),
    status           VARCHAR(20)   NOT NULL,
    priority         VARCHAR(20)   NOT NULL,
    created_at       TIMESTAMP     NOT NULL,
    due_date         DATE,
    project_id       BIGINT        NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    assigned_user_id BIGINT        REFERENCES users (id) ON DELETE SET NULL
);
