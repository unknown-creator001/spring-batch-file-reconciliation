create table invoice (id varchar(30) primary key, amount numeric(14,2) not null check (amount >= 0));
insert into invoice values ('A1',10.00),('A2',20.00),('A3',30.00);
create table reconciliation_result (
 run_key varchar(100) not null, invoice_id varchar(30) not null,
 expected numeric(14,2), actual numeric(14,2) not null,
 status varchar(20) not null check(status in ('MATCH','MISMATCH','MISSING_INVOICE')),
 primary key(run_key,invoice_id)
);
