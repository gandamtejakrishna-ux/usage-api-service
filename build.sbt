//name := """dashboard-api"""
//organization := "dashboard-api"
//
//version := "1.0-SNAPSHOT"
//
//lazy val root = (project in file(".")).enablePlugins(PlayScala)
//
//scalaVersion := "2.13.18"
//
//libraryDependencies += guice
//libraryDependencies += "org.scalatestplus.play" %% "scalatestplus-play" % "7.0.0" % Test
//libraryDependencies += "com.github.etaty" %% "rediscala" % "1.9.0"
//libraryDependencies ++= Seq(
//  guice,
//  "net.debasishg" %% "redisclient" % "3.42",
//  "com.github.ben-manes.caffeine" % "caffeine" % "3.1.8", // Redis L2 cache
//  "org.apache.cassandra" % "java-driver-core" % "4.18.0",         // Cassandra client
//  "software.amazon.awssdk" % "s3" % "2.20.25",                     // AWS S3
//  "com.typesafe.play" %% "play-json" % "2.9.4",
//  "software.aws.mcs" % "aws-sigv4-auth-cassandra-java-driver-plugin" % "4.0.9",
//  "com.github.mjakubowski84" %% "parquet4s-core" % "2.22.0",
//  "org.apache.hadoop"        %  "hadoop-client" % "3.3.6",
//  "org.apache.hadoop"        %  "hadoop-aws"    % "3.3.6",
//  // --- MySQL JDBC Driver ---
//  "org.playframework" %% "play-slick"            % "6.1.0",
//  "org.playframework" %% "play-slick-evolutions" % "6.1.0",
//  "mysql" % "mysql-connector-java" % "8.0.26",
//  "com.typesafe.play" %% "play-json" % "2.9.4",
//  "org.playframework" %% "play-jdbc" % "3.0.9",
//  "org.playframework" %% "play-jdbc-api" % "3.0.9",
//  "org.playframework" %% "play-jdbc-evolutions" % "3.0.9"
//
//)
name := "dashboard-api"
organization := "dashboard-api"
version := "1.0-SNAPSHOT"

lazy val root = (project in file(".")).enablePlugins(PlayScala)

scalaVersion := "2.13.18"

libraryDependencies ++= Seq(
  guice,

  // Test
  "org.scalatestplus.play" %% "scalatestplus-play" % "7.0.0" % Test,

  // Redis — keep only Rediscala
  "com.github.etaty" %% "rediscala" % "1.9.0",

  // Cache
  "com.github.ben-manes.caffeine" % "caffeine" % "3.1.8",

  // Cassandra
  "org.apache.cassandra" % "java-driver-core" % "4.18.0",
  "software.aws.mcs" % "aws-sigv4-auth-cassandra-java-driver-plugin" % "4.0.9",

  // S3 + Parquet
  "com.github.mjakubowski84" %% "parquet4s-core" % "2.22.0",
  "org.apache.hadoop" % "hadoop-client" % "3.3.6",
  "org.apache.hadoop" % "hadoop-aws" % "3.3.6",
  "com.amazonaws" % "aws-java-sdk-bundle" % "1.11.901",

  // MySQL
  "mysql" % "mysql-connector-java" % "8.0.33",

  // JSON
  "com.typesafe.play" %% "play-json" % "2.9.4",

  // Slick ONLY (no Play JDBC!)
  "org.playframework" %% "play-slick" % "6.1.0",
  "org.playframework" %% "play-slick-evolutions" % "6.1.0",
  "org.apache.parquet" % "parquet-avro" % "1.12.3",
  "org.apache.parquet" % "parquet-hadoop" % "1.12.3",
  "org.apache.avro" % "avro" % "1.11.1"

)

