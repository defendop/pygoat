@main def exec(cpgFile: String, symbol: String, limit: String) = {
  importCpg(cpgFile)
  val lim = try { limit.toInt } catch { case _: Exception => 50 }
  val sqlP  = "execute|executemany|executescript|raw|runQuery|executeQuery|prepareStatement|createQuery|ExecuteReader|ExecuteNonQuery|ExecuteScalar|FromSqlRaw|ExecuteSqlRaw"
  val cmdP  = "system|popen|spawn|execve|check_output|Popen|ProcessBuilder|Runtime"
  val evalP = "eval|compile|exec|__import__"
  val deseP = "loads|load|unmarshal|deserialize|fromJson|readObject|parseXML"
  val fileP = "open|write|writelines|send_file|send_from_directory|FileOutputStream|FileWriter"
  val pat   = "(?i)" + sqlP + "|" + cmdP + "|" + evalP + "|" + deseP + "|" + fileP
  val results = cpg.call.name(pat).dedup.l
  println("YAGURA_COUNT=" + results.size)
  results.take(lim).foreach { c =>
    val code = c.code.take(160).replace("\n", " ").replace("\t", " ")
    println("YAGURA_NODE\t" + c.location.filename + "\t" + c.lineNumber.getOrElse(0) + "\t" + c.name + "\t" + code)
  }
}