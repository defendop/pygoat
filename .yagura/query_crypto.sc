@main def exec(cpgFile: String, symbol: String, limit: String) = {
  importCpg(cpgFile)
  val lim = try { limit.toInt } catch { case _: Exception => 50 }
  val weakHash   = "(?i)md5|sha1|md4|md2|ripemd|whirlpool"
  val weakCipher = "(?i)DES|DES3|RC2|RC4|RC5|Blowfish|IDEA|CAST"
  val weakMode   = "(?i)ECB|new_ecb|MODE_ECB"
  val weakPRNG   = "(?i)^random$|^rand$|^randint$|^randrange$|^choice$|^shuffle$|^sample$|Math\\.random"
  val pat = s"${weakHash}|${weakCipher}|${weakMode}|${weakPRNG}"
  val results = cpg.call.name(pat).dedup.l
  println("YAGURA_COUNT=" + results.size)
  results.take(lim).foreach { c =>
    val code = c.code.take(160).replace("\n", " ").replace("\t", " ")
    println("YAGURA_NODE\t" + c.location.filename + "\t" + c.lineNumber.getOrElse(0) + "\t" + c.name + "\t" + code)
  }
}