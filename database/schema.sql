-- MySQL dump 10.13  Distrib 8.4.13, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: sgmd
-- ------------------------------------------------------
-- Server version	8.4.13

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `sgmd`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `sgmd` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `sgmd`;

--
-- Table structure for table `auditorias`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `auditorias` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `data_hora` datetime(6) NOT NULL,
  `detalhes` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `entidade` varchar(60) COLLATE utf8mb4_unicode_ci NOT NULL,
  `entidade_id` bigint DEFAULT NULL,
  `operacao` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL,
  `usuario_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_auditoria_data` (`data_hora`),
  KEY `idx_auditoria_entidade` (`entidade`),
  KEY `idx_auditoria_usuario` (`usuario_id`),
  CONSTRAINT `FKd7b67ypdg6v2ve12iwe9mfmhx` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=20 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `categorias`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categorias` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `ativo` bit(1) NOT NULL,
  `descricao` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nome` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_categoria_nome` (`nome`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `distribuicoes`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `distribuicoes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `data_hora` datetime(6) NOT NULL,
  `observacao` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `recebedor_documento` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `recebedor_nome` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `entregue_por_id` bigint NOT NULL,
  `requisicao_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_distribuicao_requisicao` (`requisicao_id`),
  KEY `FKimpsqltsj11kwffs37aaujrmj` (`entregue_por_id`),
  CONSTRAINT `FKimpsqltsj11kwffs37aaujrmj` FOREIGN KEY (`entregue_por_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKsio4f4lgeguc09j6qu11hiujt` FOREIGN KEY (`requisicao_id`) REFERENCES `requisicoes` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `estoques`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `estoques` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `atualizado_em` datetime(6) NOT NULL,
  `local_armazenamento` varchar(120) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `quantidade_atual` int NOT NULL,
  `versao` bigint DEFAULT NULL,
  `material_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_estoque_material` (`material_id`),
  CONSTRAINT `FK2xjrm4q4blmgiw34vv8738n31` FOREIGN KEY (`material_id`) REFERENCES `materiais` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `itens_requisicao`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `itens_requisicao` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `quantidade_entregue` int NOT NULL,
  `quantidade_solicitada` int NOT NULL,
  `material_id` bigint NOT NULL,
  `requisicao_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_item_requisicao_material` (`requisicao_id`,`material_id`),
  KEY `FK6ssk01whf5b8di4th2esfdh0j` (`material_id`),
  CONSTRAINT `FK6ssk01whf5b8di4th2esfdh0j` FOREIGN KEY (`material_id`) REFERENCES `materiais` (`id`),
  CONSTRAINT `FKmhatjwgggpjisw6paavg7ch1k` FOREIGN KEY (`requisicao_id`) REFERENCES `requisicoes` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `materiais`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `materiais` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `ativo` bit(1) NOT NULL,
  `codigo` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `criado_em` datetime(6) NOT NULL,
  `descricao` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `estoque_minimo` int NOT NULL,
  `nome` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `unidade_medida` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `categoria_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_material_codigo` (`codigo`),
  KEY `idx_material_nome` (`nome`),
  KEY `FKso2m52xtdgp6t0ve0cdwa59rj` (`categoria_id`),
  CONSTRAINT `FKso2m52xtdgp6t0ve0cdwa59rj` FOREIGN KEY (`categoria_id`) REFERENCES `categorias` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `movimentacoes`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movimentacoes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `data_hora` datetime(6) NOT NULL,
  `documento_fiscal` varchar(80) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `lote` varchar(60) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `observacao` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `origem` varchar(160) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `quantidade` int NOT NULL,
  `saldo_anterior` int NOT NULL,
  `saldo_posterior` int NOT NULL,
  `tipo` enum('DEVOLUCAO','ENTRADA','PERDA','SAIDA') COLLATE utf8mb4_unicode_ci NOT NULL,
  `material_id` bigint NOT NULL,
  `requisicao_id` bigint DEFAULT NULL,
  `usuario_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_mov_data` (`data_hora`),
  KEY `idx_mov_material` (`material_id`),
  KEY `idx_mov_requisicao` (`requisicao_id`),
  KEY `FKnx617rl2q4tiiqgu7uyalnl9b` (`usuario_id`),
  CONSTRAINT `FK6b3n229hivx37h71qopn5tdax` FOREIGN KEY (`material_id`) REFERENCES `materiais` (`id`),
  CONSTRAINT `FKnx617rl2q4tiiqgu7uyalnl9b` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKpnrfh8xbv8q7xxmce18vvo9pm` FOREIGN KEY (`requisicao_id`) REFERENCES `requisicoes` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `requisicoes`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `requisicoes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analisado_em` datetime(6) DEFAULT NULL,
  `criado_em` datetime(6) NOT NULL,
  `finalidade` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `motivo_rejeicao` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `observacao` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `protocolo` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('APROVADA','ENTREGUE','PENDENTE','REJEITADA') COLLATE utf8mb4_unicode_ci NOT NULL,
  `turma_destino` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  `analisado_por_id` bigint DEFAULT NULL,
  `solicitante_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_req_protocolo` (`protocolo`),
  KEY `idx_req_status` (`status`),
  KEY `idx_req_solicitante` (`solicitante_id`),
  KEY `FKtkj4y13at8tkcc2imv6lt0in0` (`analisado_por_id`),
  CONSTRAINT `FKqyl39l1cbk7f8qxax69sh88n6` FOREIGN KEY (`solicitante_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKtkj4y13at8tkcc2imv6lt0in0` FOREIGN KEY (`analisado_por_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `usuarios`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `usuarios` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `ativo` bit(1) NOT NULL,
  `cargo` varchar(80) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `cpf` varchar(14) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `criado_em` datetime(6) NOT NULL,
  `email` varchar(160) COLLATE utf8mb4_unicode_ci NOT NULL,
  `escola` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `matricula` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nome` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `perfil` enum('ADMIN','ALMOXARIFE','GESTOR','REQUISITANTE') COLLATE utf8mb4_unicode_ci NOT NULL,
  `senha` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_usuario_email` (`email`),
  UNIQUE KEY `UK2et2smpfrtsohr7w9fe1v8a5e` (`cpf`),
  KEY `idx_usuario_perfil` (`perfil`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping routines for database 'sgmd'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-02 20:23:52
