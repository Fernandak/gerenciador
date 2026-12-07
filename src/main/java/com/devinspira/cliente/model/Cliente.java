package com.devinspira.cliente.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Entity
@Data
public class Cliente {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@NotBlank(message = "Informe o nome.")
	@Size(max = 255, message = "O nome deve ter até 255 caracteres.")
	private String nome;
	@NotBlank(message = "Informe o e-mail.")
	@Email(message = "Informe um e-mail válido.")
	@Size(max = 255, message = "O e-mail deve ter até 255 caracteres.")
	private String email;

	
}
