@main def exec(cpgFile: String, symbol: String, limit: String) = {
  importCpg(cpgFile)
  val lim = try { limit.toInt } catch { case _: Exception => 50 }
  val srcCode = "(?i).*(request\\.(GET|POST|data|args|form|json|body|FILES|META)" +
    "|sys\\.argv|os\\.environ|getenv|getParameter|getQueryString|HttpServletRequest).*"
  val srcName = "(?i)input|readline|recv|receive|getenv|getParam|getQueryString|getHeader"
  val results = cpg.call.filter { c =>
    c.name.matches(srcName) || c.code.matches(srcCode)
  }.dedup.l
  println("YAGURA_COUNT=" + results.size)
  results.take(lim).foreach { c =>
    val code = c.code.take(160).replace("\n", " ").replace("\t", " ")
    println("YAGURA_NODE\t" + c.location.filename + "\t" + c.lineNumber.getOrElse(0) + "\t" + c.name + "\t" + code)
  }
}