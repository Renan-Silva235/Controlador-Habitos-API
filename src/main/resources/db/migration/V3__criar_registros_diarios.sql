CREATE TABLE registros_diarios(
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  habito_id UUID NOT NULL,
  data DATE NOT NULL,
  status VARCHAR(50) NOT NULL,
  data_atualizacao TIMESTAMP,
  CONSTRAINT fk_habito FOREIGN KEY (habito_id) REFERENCES Habitos(id) ON DELETE CASCADE,
  CONSTRAINT uk_registro_habito_data UNIQUE (habito_id, data)
);