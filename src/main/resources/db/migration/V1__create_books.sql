CREATE TABLE books (
    id             uuid         PRIMARY KEY,
    title          varchar(200) NOT NULL,
    author         varchar(120) NOT NULL,
    isbn           varchar(13)  NOT NULL,
    published_year integer,
    created_at     timestamptz  NOT NULL,
    updated_at     timestamptz  NOT NULL,
    CONSTRAINT uk_books_isbn UNIQUE (isbn)
);
