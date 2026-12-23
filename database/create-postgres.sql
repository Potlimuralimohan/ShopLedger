\set ON_ERROR_STOP on

-- Run with psql connected to the postgres database as an administrator.
SELECT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'shopledger') AS role_exists \gset
\if :role_exists
  \echo 'Role shopledger already exists. Its password is unchanged.'
\else
  CREATE ROLE shopledger LOGIN;
  \password shopledger
\endif

SELECT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'shopledger') AS db_exists \gset
\if :db_exists
  \echo 'Database shopledger already exists. Its ownership is unchanged.'
\else
  CREATE DATABASE shopledger OWNER shopledger;
  \echo 'Created database shopledger.'
\endif
