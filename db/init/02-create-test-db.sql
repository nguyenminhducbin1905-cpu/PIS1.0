-- 02-create-test-db.sql
-- Database rieng cho test (pis_test), cung cau truc khoi tao voi pis_db (schema core, ai, extension vector).
-- Docker chi chay file nay khi tao volume moi. Volume dang co: tao tay mot lan (xem README, muc Chay kiem thu).
-- Flyway cua test tu chay V1, V2... tren pis_test; khong bao gio dung du lieu that o day.

CREATE DATABASE pis_test;
\connect pis_test
CREATE SCHEMA IF NOT EXISTS core;
CREATE SCHEMA IF NOT EXISTS ai;
CREATE EXTENSION IF NOT EXISTS vector;
