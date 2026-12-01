Create database ValExpress;
GO
Use ValExpress;
GO

Create table Ubigeo (
	id int Identity(1,1) Primary Key,
	department nvarchar(20) not null,
	district nvarchar(20) not null,
	province nvarchar(20) not null,
	direction nvarchar(20) not null,
	deleted_at Datetime2 null
	);

Create table Shipping (
	id int Identity(1,1) Primary Key,
	code nvarchar(50) not null unique,
	weigh int not null,
	ubigeo_id int not null,
	statu nvarchar(20) not null,
	created_at Datetime2 null,
	Addressee_id int not null,
	deleted_at Datetime2 null,

	Constraint FK_Shipping_ubigeo Foreign Key (ubigeo_id) References Ubigeo (id)
	);

Create table Addressee (
	id int Identity(1,1) Primary Key,
	names nvarchar(100) not null,
	lastnames nvarchar(100) not null,
	number_cellphone char(9) not null,
	type_document char(3) not null,
	number_document char(12) not null,
	Shipping_id int not null,
	Ubigeo_id int not null,
	deleted_at Datetime2 null,

	Constraint FK_Addressee_Shipping Foreign Key (Shipping_id) References Shipping (id),
	Constraint FK_Addressee_Ubigeo Foreign Key (Ubigeo_id) References Ubigeo (id),
	Constraint UQ_Addressee_number_document Unique (number_document)
	);

Create table Charge (
	id int Identity(1,1) Primary Key,
	names nvarchar(30) not null,
	lastnames nvarchar(50) not null,
	Shipping_id int not null,

	Constraint FK_Charge_Shipping Foreign Key (Shipping_id) References Shipping (id)
	);
GO
