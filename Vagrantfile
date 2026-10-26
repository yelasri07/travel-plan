Vagrant.configure("2") do |config|
  config.vm.box = "ubuntu/jammy64"
  
  config.vm.network "private_network", ip: "192.168.56.73"

  config.vm.provider "virtualbox" do |vb|
    vb.memory = 8144
    vb.cpus = 6
  end

  config.vm.disk :disk, size: "150GB", primary: true

end
